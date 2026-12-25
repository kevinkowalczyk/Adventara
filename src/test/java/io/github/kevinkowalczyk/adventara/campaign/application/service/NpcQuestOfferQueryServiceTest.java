package io.github.kevinkowalczyk.adventara.campaign.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueQuestMenuQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueSelectionQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.QuestCondition;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.adapter.PlayerProgressConditionSource;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOffer;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOfferAction;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.NpcQuestDirectory;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NpcQuestOfferQueryServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("73e30a56-aada-4924-8ac3-8935963f75ab");
    private static final NpcId NPC_ID = NpcId.of("watch_captain");
    private static final QuestId QUEST_ID = QuestId.of("routes_for_the_watch");

    @Mock private QuestCatalogQuery questCatalog;
    @Mock private NpcQuestDirectory npcQuests;
    @Mock private PlayerQuestScopeQuery questScopeService;
    @Mock private DialogueDefinitionSource dialogueRepository;
    @Mock private SkillSnapshotQuery skillService;
    @Mock private QuestStatusQuery statusService;
    @Mock private EncounterStatusQuery encounterStatusService;

    private NpcQuestOfferQueryService offerQuery;

    @BeforeEach
    void setUp() {
        DialogueSelectionQueryService dialogues = new DialogueSelectionQueryService(
                new PlayerProgressConditionSource(skillService, statusService, encounterStatusService),
                dialogueRepository);
        offerQuery = new NpcQuestOfferQueryService(
                questCatalog, npcQuests, questScopeService, dialogues,
                new DialogueQuestMenuQueryService(dialogueRepository));
    }

    @Nested
    class LockedQuests {

        @Test
        void reportsUnlockOnlyWhenAllRequirementsPassForThisNpc() {
            // Arrange
            Quest quest = quest(QUEST_ID.value(), Availability.DEFAULT,
                    new CompletedQuestRequirement(QuestId.of("supplies_for_the_watch")),
                    new SkillLevelRequirement(SkillType.COMBAT, 3),
                    new TalkToNpcRequirement(NPC_ID));
            givenQueryState(
                    List.of(quest),
                    Map.of(
                            QUEST_ID, QuestStatus.LOCKED,
                            QuestId.of("supplies_for_the_watch"), QuestStatus.COMPLETED),
                    List.of(new SkillSnapshot(3, 0, SkillType.COMBAT)),
                    Set.of(QUEST_ID),
                    List.of());

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).containsExactly(new NpcQuestOffer(
                    NPC_ID, QUEST_ID, NpcQuestOfferAction.UNLOCK_AT_NPC));
            verify(statusService).allFor(PLAYER_ID);
            verify(skillService).snapshotsOf(PLAYER_ID);
            verify(encounterStatusService).allFor(PLAYER_ID);
        }

        @Test
        void keepsQuestHiddenWhenAnyRequirementFails() {
            // Arrange
            Quest wrongNpcQuest = quest("wrong_npc", Availability.DEFAULT,
                    new TalkToNpcRequirement(NpcId.of("miner")));
            Quest missingPrerequisiteQuest = quest("missing_prerequisite", Availability.DEFAULT,
                    new CompletedQuestRequirement(QuestId.of("unfinished")));
            Quest insufficientSkillQuest = quest("insufficient_skill", Availability.DEFAULT,
                    new SkillLevelRequirement(SkillType.COMBAT, 4));
            givenQueryState(
                    List.of(wrongNpcQuest, missingPrerequisiteQuest, insufficientSkillQuest),
                    Map.of(
                            QuestId.of("wrong_npc"), QuestStatus.LOCKED,
                            QuestId.of("missing_prerequisite"), QuestStatus.LOCKED,
                            QuestId.of("insufficient_skill"), QuestStatus.LOCKED),
                    List.of(new SkillSnapshot(3, 0, SkillType.COMBAT)),
                    Set.of(QuestId.of("wrong_npc"), QuestId.of("missing_prerequisite"), QuestId.of("insufficient_skill")),
                    List.of());

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers)
                    .as("wrong NPC, incomplete quest and low skill must each fail the shared AND rules")
                    .isEmpty();
        }

        @Test
        void doesNotTreatMissingStatusAsLocked() {
            // Arrange
            Quest quest = quest(QUEST_ID.value(), Availability.DEFAULT);
            givenQueryState(List.of(quest), Map.of(), List.of(), Set.of(QUEST_ID), List.of());

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers)
                    .as("missing player data must not create an unlock offer")
                    .isEmpty();
        }
    }

    @Nested
    class Scope {

        @Test
        void respectsCurrentQuestScopeAndDefaultAvailability() {
            // Arrange
            Quest inScope = quest("in_scope", Availability.DEFAULT);
            Quest outsideScope = quest("outside_scope", Availability.DEFAULT);
            Quest dialogueOnly = quest("dialogue_only", Availability.DIALOGUE);
            givenQueryState(
                    List.of(inScope, outsideScope, dialogueOnly),
                    Map.of(
                            QuestId.of("in_scope"), QuestStatus.LOCKED,
                            QuestId.of("outside_scope"), QuestStatus.LOCKED,
                            QuestId.of("dialogue_only"), QuestStatus.LOCKED),
                    List.of(),
                    Set.of(QuestId.of("in_scope"), QuestId.of("dialogue_only")),
                    List.of());

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).containsExactly(new NpcQuestOffer(
                    NPC_ID, QuestId.of("in_scope"), NpcQuestOfferAction.UNLOCK_AT_NPC));
        }
    }

    @Nested
    class StartedOrFinishedQuests {

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"ACTIVE", "READY", "COMPLETED"})
        void doesNotTreatStartedOrFinishedQuestAsANewOffer(QuestStatus status) {
            // Arrange
            Quest quest = quest(QUEST_ID.value(), Availability.DEFAULT);
            givenQueryState(
                    List.of(quest), Map.of(QUEST_ID, status), List.of(), Set.of(QUEST_ID), List.of());

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).isEmpty();
        }
    }

    @Nested
    class AcceptanceActions {

        @Test
        void separatesJournalAcceptanceFromNpcFallbackAcceptance() {
            // Arrange
            Quest quest = quest(QUEST_ID.value(), Availability.DEFAULT);
            givenQueryState(
                    List.of(quest),
                    Map.of(QUEST_ID, QuestStatus.UNLOCKED),
                    List.of(),
                    Set.of(QUEST_ID),
                    List.of());

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).containsExactly(
                    new NpcQuestOffer(NPC_ID, QUEST_ID, NpcQuestOfferAction.ACCEPT_FROM_JOURNAL),
                    new NpcQuestOffer(NPC_ID, QUEST_ID, NpcQuestOfferAction.ACCEPT_AT_NPC));
        }

        @Test
        void returnsEachStatusActionOnceWithoutChangingQuestState() {
            // Arrange
            Quest quest = quest("repeatable", Availability.DEFAULT);
            givenQueryState(
                    List.of(quest, quest),
                    Map.of(QuestId.of("repeatable"), QuestStatus.UNLOCKED),
                    List.of(),
                    Set.of(QuestId.of("repeatable")),
                    List.of());

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).containsExactly(
                    new NpcQuestOffer(NPC_ID, QuestId.of("repeatable"), NpcQuestOfferAction.ACCEPT_FROM_JOURNAL),
                    new NpcQuestOffer(NPC_ID, QuestId.of("repeatable"), NpcQuestOfferAction.ACCEPT_AT_NPC));
        }
    }

    @Nested
    class DialogueSelection {

        @Test
        void keepsJournalActionButHidesNpcFallbackWhenDialogueIsSelected() {
            // Arrange
            Quest quest = quest(QUEST_ID.value(), Availability.DEFAULT);
            Dialogue selectedDialogue = new Dialogue(DialogueId.of("selected"), "start", Map.of());
            givenQueryState(
                    List.of(quest),
                    Map.of(QUEST_ID, QuestStatus.UNLOCKED),
                    List.of(),
                    Set.of(QUEST_ID),
                    List.of(selectedDialogue));

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).containsExactly(new NpcQuestOffer(
                    NPC_ID, QUEST_ID, NpcQuestOfferAction.ACCEPT_FROM_JOURNAL));
        }

        @Test
        void allowsNpcFallbackWhenConfiguredDialogueConditionsAreNotMet() {
            // Arrange
            Quest quest = quest(QUEST_ID.value(), Availability.DEFAULT);
            Dialogue unavailableDialogue = new Dialogue(DialogueId.of("after_completion"),
                    "start",
                    Map.of(),
                    List.of(new QuestCondition(QuestId.of("prerequisite"), QuestStatus.COMPLETED)),
                    10);
            givenQueryState(
                    List.of(quest),
                    Map.of(QUEST_ID, QuestStatus.LOCKED, QuestId.of("prerequisite"), QuestStatus.ACTIVE),
                    List.of(),
                    Set.of(QUEST_ID),
                    List.of(unavailableDialogue));

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).containsExactly(new NpcQuestOffer(
                    NPC_ID, QUEST_ID, NpcQuestOfferAction.UNLOCK_AT_NPC));
        }

        @Test
        void returnsEmptyWhenSelectedDialogueHasNoJournalFallback() {
            // Arrange
            Quest quest = quest(QUEST_ID.value(), Availability.DEFAULT);
            Dialogue selectedDialogue = new Dialogue(DialogueId.of("selected"), "start", Map.of());
            givenQueryState(
                    List.of(quest),
                    Map.of(QUEST_ID, QuestStatus.LOCKED),
                    List.of(),
                    Set.of(QUEST_ID),
                    List.of(selectedDialogue));

            // Act
            List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers)
                    .as("a selected conversation suppresses the direct NPC menu fallback")
                    .isEmpty();
        }
    }

    private void givenQueryState(
            List<Quest> candidateQuests,
            Map<QuestId, QuestStatus> questStatuses,
            List<SkillSnapshot> skills,
            Set<QuestId> visibleQuestIds,
            List<Dialogue> dialogues
    ) {
        when(npcQuests.offersFor(NPC_ID)).thenReturn(candidateQuests);
        candidateQuests.stream().distinct().forEach(quest ->
                lenient().when(questCatalog.getQuest(quest.id())).thenReturn(Optional.of(quest)));
        when(questScopeService.getCurrentQuestIds(PLAYER_ID)).thenReturn(visibleQuestIds);
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(dialogues);
        when(statusService.allFor(PLAYER_ID)).thenReturn(new PlayerQuestStatuses(PLAYER_ID, questStatuses));
        when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.copyOf(skills));
        when(encounterStatusService.allFor(PLAYER_ID)).thenReturn(new PlayerEncounterStatuses(PLAYER_ID, Map.<EncounterId, EncounterStatus>of()));
    }

    private static Quest quest(String id, Availability method, Requirement... requirements) {
        return Quest.builder()
                .id(QuestId.of(id))
                .name(id)
                .method(method)
                .questType(QuestType.EXPLORATION)
                .requirements(List.of(requirements))
                .build();
    }
}
