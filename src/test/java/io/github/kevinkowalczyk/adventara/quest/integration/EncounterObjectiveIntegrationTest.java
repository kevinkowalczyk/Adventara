package io.github.kevinkowalczyk.adventara.quest.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterOutcomeService;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener.EncounterOutcomeListener;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaimState;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.ObjectiveFactory;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.CategoryRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.EncounterObjectiveRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveSourceRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.EncounterQuestProgressListener;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.cache.QuestLogCache;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.TestRewardItemTypeCatalog;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** End-to-end encounter objective validation, event filtering, repeat wins, and reward claims. */
class EncounterObjectiveIntegrationTest {

    private static final QuestId QUEST_ID = QuestId.of("ruins_victory");
    private static final ObjectiveKey OBJECTIVE_KEY = ObjectiveKey.of("win_the_fight");
    private static final EncounterId TARGET_ENCOUNTER = EncounterId.of("morwens_end");
    private static final EncounterId OTHER_ENCOUNTER = EncounterId.of("farmer_rescue");
    private static final UUID PLAYER_ID = UUID.fromString("3e9a3af8-26d1-4a48-9b70-06f2b3a9f3e8");
    private static final String QUEST_YAML = """
            id: ruins_victory
            name: Victory at the Ruins
            description: Defeat the encounter at the ruins.
            objectives:
              win_the_fight:
                title: Win the Battle at the Ruins
                type: COMPLETE_ENCOUNTER
                encounter: morwens_end
            rewards:
              money: 50
            """;

    private EventBus eventBus;
    private PlayerLoadCoordinator playerLoads;
    private EncounterCache encounterCache;
    private EncounterOutcomeListener encounterOutcomeListener;
    private QuestLogCache questLogs;
    private QuestProgressService progressService;
    private Quest quest;
    private QuestLog log;
    private PlayerLoadCoordinator.Session login;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        var subscriptions = new GreenrobotDomainEventSubscriptions(eventBus);
        var publisher = new GreenrobotDomainEventPublisher(eventBus);
        playerLoads = new PlayerLoadCoordinator();

        var dirty = new PlayerDataCache();
        encounterCache = new EncounterCache(dirty);
        var encounterOutcomeService = new EncounterOutcomeService(encounterCache, publisher);
        encounterOutcomeListener = new EncounterOutcomeListener(
                subscriptions, publisher, encounterOutcomeService, playerLoads);
        encounterOutcomeListener.registerEventHandlers();

        quest = parseAndBuildQuest();
        var catalog = InMemoryQuestDefinitions.catalogOf(List.of(quest));
        questLogs = new QuestLogCache(dirty);
        progressService = new QuestProgressService(questLogs, catalog, publisher);

        var progressListener = new EncounterQuestProgressListener(subscriptions, progressService, playerLoads);
        progressListener.registerEventHandlers();

        login = PlayerLogins.join(playerLoads, PLAYER_ID);
        log = QuestLog.empty(PLAYER_ID);
        log.addMissing(List.of(QUEST_ID));
        playerLoads.applyLoadedData(login, () -> {
            questLogs.put(log);
            encounterCache.putAll(new PlayerEncounterStatuses(
                    PLAYER_ID, Map.of(TARGET_ENCOUNTER, EncounterStatus.INCOMPLETE)));
        });
    }

    @Nested
    class DefinitionValidationAndMapping {

        @Test
        void parsesValidatesAndMapsEncounterObjectiveAsFightingQuest() {
            // Assert
            assertThat(quest.questType()).isEqualTo(QuestType.FIGHTING);
            assertThat(quest.objectives()).singleElement().satisfies(objective -> {
                assertThat(objective).isInstanceOf(EncounterObjective.class);
                assertThat(objective.getKey()).isEqualTo(OBJECTIVE_KEY);
                assertThat(objective.getTitle()).isEqualTo("Win the Battle at the Ruins");
                assertThat(objective.getAmount()).isEqualTo(1);
                assertThat(((EncounterObjective) objective).encounterId()).isEqualTo(TARGET_ENCOUNTER);
            });
        }
    }

    @Nested
    class Progression {

        @Test
        void ignoresPreviousWinBeforeQuestIsActivated() {
            // Arrange - player already won the encounter earlier in another context
            publishResult(TARGET_ENCOUNTER, login.generation(), EncounterOutcome.COMPLETED);
            assertThat(encounterCache.get(PLAYER_ID, TARGET_ENCOUNTER)).contains(EncounterStatus.COMPLETED);

            // Act - activate the quest afterwards
            log.unlock(QUEST_ID);
            log.activate(quest);

            // Assert - stored encounter completion gives no credit
            assertThat(log.statusOf(QUEST_ID)).contains(QuestStatus.ACTIVE);
            assertThat(progressService.currentProgress(PLAYER_ID, QUEST_ID, OBJECTIVE_KEY)).isZero();
        }

        @Test
        void ignoresFailureAndUnrelatedFightWhileActive() {
            // Arrange
            activateQuest();

            // Act
            publishResult(TARGET_ENCOUNTER, login.generation(), EncounterOutcome.FAILED);
            publishResult(OTHER_ENCOUNTER, login.generation(), EncounterOutcome.COMPLETED);

            // Assert
            assertThat(log.statusOf(QUEST_ID)).contains(QuestStatus.ACTIVE);
            assertThat(progressService.currentProgress(PLAYER_ID, QUEST_ID, OBJECTIVE_KEY)).isZero();
        }

        @Test
        void countsRepeatWinAfterPriorCompletionAndEnablesRewardClaim() {
            // Arrange - encounter status is already COMPLETED before the quest starts
            playerLoads.applyLoadedData(login, () -> encounterCache.putAll(
                    new PlayerEncounterStatuses(PLAYER_ID, Map.of(TARGET_ENCOUNTER, EncounterStatus.COMPLETED))));
            activateQuest();

            // Act - player wins the encounter again while the quest is active
            publishResult(TARGET_ENCOUNTER, login.generation(), EncounterOutcome.COMPLETED);

            // Assert - quest moves to READY and reward claim is available
            assertThat(log.statusOf(QUEST_ID)).contains(QuestStatus.READY);
            assertThat(log.interactionTarget(QUEST_ID)).contains(QuestStatus.COMPLETED);

            boolean completed = log.complete(quest, Instant.parse("2026-01-01T12:00:00Z"));
            assertThat(completed).isTrue();
            assertThat(log.statusOf(QUEST_ID)).contains(QuestStatus.COMPLETED);
            assertThat(log.rewardClaims()).singleElement().satisfies(claim -> {
                assertThat(claim.state()).isEqualTo(RewardClaimState.OPEN);
                assertThat(claim.reward()).isEqualTo(new BuiltInReward(RewardType.MONEY, 50));
            });
        }

        @Test
        void ignoresResultFromEarlierLoginGeneration() {
            // Arrange
            activateQuest();
            long staleGeneration = login.generation();
            var newerLogin = PlayerLogins.join(playerLoads, PLAYER_ID);
            playerLoads.applyLoadedData(newerLogin, () -> { });

            // Act
            publishResult(TARGET_ENCOUNTER, staleGeneration, EncounterOutcome.COMPLETED);

            // Assert
            assertThat(log.statusOf(QUEST_ID)).contains(QuestStatus.ACTIVE);
            assertThat(progressService.currentProgress(PLAYER_ID, QUEST_ID, OBJECTIVE_KEY)).isZero();
        }
    }

    private void activateQuest() {
        log.unlock(QUEST_ID);
        log.activate(quest);
    }

    private void publishResult(EncounterId encounterId, long generation, EncounterOutcome outcome) {
        encounterOutcomeListener.publish(
                new EncounterFinishedEvent(UUID.randomUUID(), PLAYER_ID, encounterId, generation, outcome))
                .toCompletableFuture()
                .join();
    }

    private static Quest parseAndBuildQuest() {
        QuestConfig config = new YamlQuestParserImpl()
                .parse(new ByteArrayInputStream(QUEST_YAML.getBytes(StandardCharsets.UTF_8)));
        QuestValidator validator = new QuestValidator(List.of(
                new ObjectivesRule(),
                new ObjectiveSourceRule(TestGameplaySourceCatalog.vanilla(), TestRewardItemTypeCatalog.vanilla()),
                new ObjectivesUniqueTargetRule(),
                new EncounterObjectiveRule(() -> Set.of(TARGET_ENCOUNTER)),
                new CategoryRule()));
        assertThat(validator.validateAll(List.of(config), List.of(), Set.of(), Set.of()).lines()).isEmpty();

        ObjectiveFactory factory = new ObjectiveFactory(TestAreas.catalog());
        Map.Entry<String, ObjectiveConfig> entry = config.getObjectives().entrySet().iterator().next();
        Objective objective = factory.create(entry.getKey(), entry.getValue());
        return Quest.builder()
                .id(QUEST_ID)
                .name(config.getName())
                .description(config.getDescription())
                .questType(config.objectiveCategories().iterator().next())
                .objectives(List.of(objective))
                .rewards(List.of(new BuiltInReward(RewardType.MONEY, 50)))
                .build();
    }
}
