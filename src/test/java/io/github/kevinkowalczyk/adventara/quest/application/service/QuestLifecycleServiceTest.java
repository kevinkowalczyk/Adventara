package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.RequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestProgressStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Exercises the lifecycle against in-memory ports instead of the event bus, caches or database. */
class QuestLifecycleServiceTest {

    private static final QuestId QUEST = QuestId.of("gather_timber");
    private static final QuestId FOLLOW_UP = QuestId.of("build_barricade");
    private static final QuestId NPC_QUEST = QuestId.of("talk_to_the_miner");
    private static final QuestId DIALOGUE_QUEST = QuestId.of("secret_errand");
    private static final QuestId SKILLED_QUEST = QuestId.of("veteran_patrol");
    private static final QuestId OUT_OF_SCOPE_QUEST = QuestId.of("other_campaign_quest");
    private static final QuestId NPC = QuestId.of("miner");
    private static final NpcId NPC_ID = NpcId.of("miner");

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestLogRepository statuses = new InMemoryQuestLogRepository();
    private final InMemoryQuestProgressStore progress = new InMemoryQuestProgressStore();
    private final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();
    private final Set<QuestId> playableQuests = new HashSet<>(
            Set.of(QUEST, FOLLOW_UP, NPC_QUEST, DIALOGUE_QUEST, SKILLED_QUEST));
    private List<SkillSnapshot> skills = List.of();

    private final QuestCatalogService catalog = InMemoryQuestDefinitions.catalogOf(List.of(
            quest(QUEST.value(), Availability.DEFAULT, List.of()),
            quest(FOLLOW_UP.value(), Availability.DEFAULT, List.of(new CompletedQuestRequirement(QUEST))),
            quest(NPC_QUEST.value(), Availability.DEFAULT, List.of(new TalkToNpcRequirement(NPC_ID))),
            quest(DIALOGUE_QUEST.value(), Availability.DIALOGUE, List.of()),
            quest(SKILLED_QUEST.value(), Availability.DEFAULT,
                    List.of(new SkillLevelRequirement(SkillType.COMBAT, 3))),
            quest(OUT_OF_SCOPE_QUEST.value(), Availability.DEFAULT, List.of())));

    private final RequirementContextSource requirementContexts = (player, completed, npcId) ->
            new RequirementContext(completed, skills, npcId);

    private final QuestLifecycleService lifecycle = new QuestLifecycleService(
            catalog,
            statuses,
            new QuestProgressService(progress, catalog, events),
            requirementContexts,
            player -> Set.copyOf(playableQuests),
            events);

    @Nested
    class Interact {

        @Test
        void activatesUnlockedQuestAndStartsTracking() {
            // Arrange
            given(QUEST, QuestStatus.UNLOCKED);

            // Act
            lifecycle.interact(player, QUEST);

            // Assert
            assertThat(statuses.get(player, QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(progress.get(player, QUEST)).isPresent();
            assertThat(events.events()).extracting(Object::getClass)
                    .containsExactly(QuestStatusUpdatedEvent.class, QuestActivatedEvent.class);
        }

        @Test
        void publishesTheStatusUpdateBeforeTrackingStartsAndActivationAfterwards() {
            // Arrange
            given(QUEST, QuestStatus.UNLOCKED);
            List<String> trace = new ArrayList<>();
            DomainEventPublisher tracing = event -> trace.add(
                    event.getClass().getSimpleName() + " tracked=" + progress.get(player, QUEST).isPresent());
            QuestLifecycleService tracedLifecycle = new QuestLifecycleService(catalog, statuses,
                    new QuestProgressService(progress, catalog, events), requirementContexts,
                    player -> Set.copyOf(playableQuests), tracing);

            // Act
            tracedLifecycle.interact(player, QUEST);

            // Assert
            assertThat(trace).containsExactly(
                    "QuestStatusUpdatedEvent tracked=false", "QuestActivatedEvent tracked=true");
        }

        @Test
        void completesReadyQuestPublishesCompletionAndUnlocksDependents() {
            // Arrange
            given(QUEST, QuestStatus.READY);
            given(FOLLOW_UP, QuestStatus.LOCKED);

            // Act
            lifecycle.interact(player, QUEST);

            // Assert
            assertThat(statuses.get(player, QUEST)).contains(QuestStatus.COMPLETED);
            assertThat(statuses.get(player, FOLLOW_UP)).contains(QuestStatus.UNLOCKED);
            assertThat(events.eventsOf(QuestCompletedEvent.class)).singleElement()
                    .satisfies(event -> assertThat(event.getQuestId()).isEqualTo(QUEST));
            assertThat(events.events()).extracting(Object::getClass).containsSubsequence(
                    QuestCompletedEvent.class, QuestUnlockedEvent.class);
        }

        @Test
        void doesNotCompleteReadyQuestOutsidePlayableCampaignScope() {
            // Arrange
            given(QUEST, QuestStatus.READY);
            playableQuests.remove(QUEST);

            // Act
            lifecycle.interact(player, QUEST);

            // Assert
            assertThat(statuses.get(player, QUEST)).contains(QuestStatus.READY);
            assertThat(events.events()).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "ACTIVE", "COMPLETED"})
        void ignoresStatusesWithoutPlayerTransition(QuestStatus status) {
            // Arrange
            given(QUEST, status);

            // Act
            lifecycle.interact(player, QUEST);

            // Assert
            assertThat(statuses.get(player, QUEST)).contains(status);
            assertThat(events.events()).isEmpty();
        }

        @Test
        void ignoresQuestWithoutStatus() {
            // Act
            lifecycle.interact(player, QuestId.of("missing_quest"));

            // Assert
            assertThat(statuses.getAll(player).statuses()).isEmpty();
            assertThat(events.events()).isEmpty();
        }
    }

    @Nested
    class InteractAtNpc {

        @Test
        void unlocksAndAcceptsLockedQuestInOneClickWhenNpcRequirementIsMet() {
            // Arrange
            given(NPC_QUEST, QuestStatus.LOCKED);

            // Act
            lifecycle.interactAtNpc(player, NPC_QUEST, NPC_ID);

            // Assert
            assertThat(statuses.get(player, NPC_QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(progress.get(player, NPC_QUEST)).isPresent();
            assertThat(events.events()).extracting(Object::getClass).containsExactly(
                    QuestStatusUpdatedEvent.class, QuestUnlockedEvent.class,
                    QuestStatusUpdatedEvent.class, QuestActivatedEvent.class);
        }

        @Test
        void keepsQuestLockedWhileOtherRequirementsAreMissing() {
            // Arrange
            Quest guarded = quest("guarded", Availability.DEFAULT, List.of(
                    new TalkToNpcRequirement(NPC_ID), new CompletedQuestRequirement(QUEST)));
            QuestCatalogService guardedCatalog = InMemoryQuestDefinitions.catalogOf(List.of(guarded));
            QuestLifecycleService guardedLifecycle = new QuestLifecycleService(guardedCatalog, statuses,
                    new QuestProgressService(progress, guardedCatalog, events),
                    requirementContexts, player -> Set.of(QuestId.of("guarded")), events);
            given(QuestId.of("guarded"), QuestStatus.LOCKED);

            // Act
            guardedLifecycle.interactAtNpc(player, QuestId.of("guarded"), NPC_ID);

            // Assert
            assertThat(statuses.get(player, QuestId.of("guarded"))).contains(QuestStatus.LOCKED);
            assertThat(events.events()).isEmpty();
        }

        @Test
        void keepsQuestLockedForAnotherNpc() {
            // Arrange
            given(NPC_QUEST, QuestStatus.LOCKED);

            // Act
            lifecycle.interactAtNpc(player, NPC_QUEST, NpcId.of("farmer"));

            // Assert
            assertThat(statuses.get(player, NPC_QUEST)).contains(QuestStatus.LOCKED);
            assertThat(events.events()).isEmpty();
        }

        @Test
        void keepsQuestWithoutDefinitionLocked() {
            // Arrange
            given(QuestId.of("removed_quest"), QuestStatus.LOCKED);

            // Act
            lifecycle.interactAtNpc(player, QuestId.of("removed_quest"), NPC_ID);

            // Assert
            assertThat(statuses.get(player, QuestId.of("removed_quest"))).contains(QuestStatus.LOCKED);
            assertThat(events.events()).isEmpty();
        }

        @Test
        void acceptsUnlockedAndHandsInReadyQuests() {
            // Arrange
            given(NPC_QUEST, QuestStatus.UNLOCKED);
            given(QUEST, QuestStatus.READY);

            // Act
            lifecycle.interactAtNpc(player, NPC_QUEST, NPC_ID);
            lifecycle.interactAtNpc(player, QUEST, NPC_ID);

            // Assert
            assertThat(statuses.get(player, NPC_QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(statuses.get(player, QUEST)).contains(QuestStatus.COMPLETED);
        }
    }

    @Nested
    class AcceptFromDialogue {

        @Test
        void unlocksAndActivatesLockedQuestWithoutCheckingRequirements() {
            // Arrange
            given(FOLLOW_UP, QuestStatus.LOCKED);

            // Act
            AcceptanceResult result = lifecycle.acceptFromDialogue(player, FOLLOW_UP);

            // Assert
            assertThat(result).isEqualTo(AcceptanceResult.ACCEPTED);
            assertThat(statuses.get(player, FOLLOW_UP)).contains(QuestStatus.ACTIVE);
            assertThat(progress.get(player, FOLLOW_UP)).isPresent();
            assertThat(events.events()).extracting(Object::getClass).containsSubsequence(
                    QuestUnlockedEvent.class, QuestActivatedEvent.class);
        }

        @Test
        void activatesUnlockedQuest() {
            // Arrange
            given(DIALOGUE_QUEST, QuestStatus.UNLOCKED);

            // Act
            AcceptanceResult result = lifecycle.acceptFromDialogue(player, DIALOGUE_QUEST);

            // Assert
            assertThat(result).isEqualTo(AcceptanceResult.ACCEPTED);
            assertThat(statuses.get(player, DIALOGUE_QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(events.eventsOf(QuestUnlockedEvent.class)).isEmpty();
        }

        @ParameterizedTest
        @CsvSource({
                "ACTIVE, ALREADY_ACTIVE",
                "READY, ALREADY_READY",
                "COMPLETED, ALREADY_COMPLETED"
        })
        void reportsStartedQuestsWithoutChangingThem(
                QuestStatus status, AcceptanceResult expected) {
            // Arrange
            given(DIALOGUE_QUEST, status);

            // Act
            AcceptanceResult result = lifecycle.acceptFromDialogue(player, DIALOGUE_QUEST);

            // Assert
            assertThat(result).isEqualTo(expected);
            assertThat(statuses.get(player, DIALOGUE_QUEST)).contains(status);
            assertThat(events.events()).isEmpty();
        }

        @Test
        void reportsUnknownQuest() {
            // Act
            AcceptanceResult result = lifecycle.acceptFromDialogue(player, QuestId.of("missing_quest"));

            // Assert
            assertThat(result).isEqualTo(AcceptanceResult.QUEST_NOT_FOUND);
            assertThat(events.events()).isEmpty();
        }
    }

    @Nested
    class MarkReady {

        @Test
        void movesActiveQuestToReadyAndDropsItsProgress() {
            // Arrange
            given(QUEST, QuestStatus.UNLOCKED);
            lifecycle.interact(player, QUEST);

            // Act
            lifecycle.markReady(player, QUEST);

            // Assert
            assertThat(statuses.get(player, QUEST)).contains(QuestStatus.READY);
            assertThat(progress.get(player, QUEST)).isEmpty();
            assertThat(progress.pendingRemovals(player)).containsExactly(QUEST);
        }

        @Test
        void publishesTheStatusUpdateWhileTrackingIsStillRunning() {
            // Arrange
            given(QUEST, QuestStatus.UNLOCKED);
            lifecycle.interact(player, QUEST);
            List<String> trace = new ArrayList<>();
            DomainEventPublisher tracing = event -> trace.add(
                    event.getClass().getSimpleName() + " tracked=" + progress.get(player, QUEST).isPresent());
            QuestLifecycleService tracedLifecycle = new QuestLifecycleService(catalog, statuses,
                    new QuestProgressService(progress, catalog, events), requirementContexts,
                    player -> Set.copyOf(playableQuests), tracing);

            // Act
            tracedLifecycle.markReady(player, QUEST);

            // Assert
            assertThat(trace).containsExactly("QuestStatusUpdatedEvent tracked=true");
            assertThat(progress.get(player, QUEST)).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "UNLOCKED", "READY", "COMPLETED"})
        void ignoresQuestsThatAreNotActive(QuestStatus status) {
            // Arrange
            given(QUEST, status);

            // Act
            lifecycle.markReady(player, QUEST);

            // Assert
            assertThat(statuses.get(player, QUEST)).contains(status);
            assertThat(progress.pendingRemovals(player)).isEmpty();
        }
    }

    @Nested
    class UnlockEligible {

        @Test
        void unlocksLockedQuestsWhoseRequirementsAreMet() {
            // Arrange
            given(QUEST, QuestStatus.COMPLETED);
            given(FOLLOW_UP, QuestStatus.LOCKED);

            // Act
            lifecycle.unlockEligible(player);

            // Assert
            assertThat(statuses.get(player, FOLLOW_UP)).contains(QuestStatus.UNLOCKED);
            assertThat(events.eventsOf(QuestUnlockedEvent.class))
                    .extracting(QuestUnlockedEvent::getQuestId)
                    .containsExactly(FOLLOW_UP);
        }

        @Test
        void keepsQuestLockedWhileRequirementsAreMissing() {
            // Arrange
            given(QUEST, QuestStatus.ACTIVE);
            given(FOLLOW_UP, QuestStatus.LOCKED);
            given(NPC_QUEST, QuestStatus.LOCKED);

            // Act
            lifecycle.unlockEligible(player);

            // Assert
            assertThat(statuses.get(player, FOLLOW_UP)).contains(QuestStatus.LOCKED);
            assertThat(statuses.get(player, NPC_QUEST))
                    .as("talk-to-NPC requirements are only met during an NPC interaction")
                    .contains(QuestStatus.LOCKED);
            assertThat(events.events()).isEmpty();
        }

        @ParameterizedTest(name = "{0} {1} -> unlocked: {2}")
        @CsvSource({
                "COMBAT, 2, false",
                "COMBAT, 3, true",
                "COMBAT, 5, true",
                "MINING, 10, false"
        })
        void comparesSkillLevelsFromTheContextSource(
                SkillType skill, int level, boolean unlocked) {
            // Arrange
            skills = List.of(new SkillSnapshot(level, 0, skill));
            given(SKILLED_QUEST, QuestStatus.LOCKED);

            // Act
            lifecycle.unlockEligible(player);

            // Assert
            assertThat(statuses.get(player, SKILLED_QUEST))
                    .contains(unlocked ? QuestStatus.UNLOCKED : QuestStatus.LOCKED);
        }

        @Test
        void neverUnlocksDialogueQuestsAutomatically() {
            // Arrange
            given(DIALOGUE_QUEST, QuestStatus.LOCKED);

            // Act
            lifecycle.unlockEligible(player);

            // Assert
            assertThat(statuses.get(player, DIALOGUE_QUEST)).contains(QuestStatus.LOCKED);
        }

        @Test
        void leavesQuestsOutsidePlayableScopeUntouched() {
            // Arrange
            given(OUT_OF_SCOPE_QUEST, QuestStatus.LOCKED);

            // Act
            lifecycle.unlockEligible(player);

            // Assert
            assertThat(statuses.get(player, OUT_OF_SCOPE_QUEST)).contains(QuestStatus.LOCKED);
        }

        @Test
        void onlyChecksTheSuppliedQuestsOnce() {
            // Arrange
            given(QUEST, QuestStatus.LOCKED);
            given(OUT_OF_SCOPE_QUEST, QuestStatus.LOCKED);

            // Act
            lifecycle.unlockEligible(player, List.of(QUEST, QUEST));

            // Assert
            assertThat(statuses.get(player, QUEST)).contains(QuestStatus.UNLOCKED);
            assertThat(statuses.get(player, OUT_OF_SCOPE_QUEST)).contains(QuestStatus.LOCKED);
            assertThat(events.eventsOf(QuestUnlockedEvent.class)).hasSize(1);
        }

        @Test
        void doesNotTouchQuestsThatAreAlreadyUnlockedOrStarted() {
            // Arrange
            Map.of(QUEST, QuestStatus.UNLOCKED, FOLLOW_UP, QuestStatus.ACTIVE)
                    .forEach(QuestLifecycleServiceTest.this::given);

            // Act
            lifecycle.unlockEligible(player);

            // Assert
            assertThat(events.events()).isEmpty();
        }
    }

    private void given(QuestId questId, QuestStatus status) {
        statuses.put(player, questId, status);
    }

    private static Quest quest(String key, Availability availability, List<Requirement> requirements) {
        return Quest.builder()
                .id(QuestId.of(key))
                .name(key)
                .method(availability)
                .requirements(requirements)
                .objectives(List.<Objective>of(
                        new BlockTagObjective(ObjectiveKey.of("logs"), "Collect logs", new BlockTagKey("minecraft:logs"), 3)))
                .build();
    }
}
