package de.htwsaar.stl.adventara.quest.infrastructure.persistence.integration;

import de.htwsaar.stl.adventara.TestConfig;
import de.htwsaar.stl.adventara.quest.domain.definition.registry.QuestRegistry;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.QuestDefinitionCleanupMode;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import de.htwsaar.stl.testconfig.DaoIntegrationQuestTestConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        TestConfig.class,
        DaoIntegrationQuestTestConfig.class
})
class QuestDefinitionSynchronizerTest {

    private static final String UPDATED_GATHER_TIMBER_QUEST_NAME = "Gather Timber for the Village Guard";
    private static final QuestType UPDATED_GATHER_TIMBER_QUEST_TYPE = QuestType.FIGHTING;
    private static final String MISSING_QUEST_KEY = "missing_quest";

    private final MutableQuestService service = new MutableQuestService();

    @Autowired
    private QuestDefinitionRepository repository;

    private QuestDefinitionSynchronizer synchronizer;

    @Autowired
    private QuestRegistry registry;

    @BeforeEach
    void setUp() {
        synchronizer = new QuestDefinitionSynchronizer(service, repository);
    }

    @Test
    void synchronize_ShouldUpsertLoadedQuestMetadata() {
        // Arrange
        Quest quest = getQuest(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID);

        service.setQuests(quest);

        // Act
        synchronizer.synchronize();

        // Assert
        assertThat(repository.findIdByKey(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID))
                .as("synchronize should upsert quest metadata")
                .isPresent();
    }

    @Test
    void synchronize_ShouldUpdateExistingDefinitionWhenQuestMetadataChanges() {
        // Arrange: first simulated YAML load
        service.setQuests(getQuest(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID));
        synchronizer.synchronize();

        long initialDatabaseId = repository.findIdByKey(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID)
                .orElseThrow();

        // Arrange: second simulated YAML load with the same stable key
        Quest changedQuest = getQuest(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID);
        changedQuest.setName(UPDATED_GATHER_TIMBER_QUEST_NAME);
        changedQuest.setQuestType(UPDATED_GATHER_TIMBER_QUEST_TYPE);
        changedQuest.setDeprecated(true);
        service.setQuests(changedQuest);

        // Act
        synchronizer.synchronize();

        // Assert
        assertThat(repository.findIdByKey(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID))
                .as("an update must retain the internal database identifier")
                .hasValue(initialDatabaseId);

        assertThat(repository.findByKey(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID))
                .as("synchronize should update all mutable quest metadata")
                .contains(new QuestDefinitionRecord(
                        DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID,
                        UPDATED_GATHER_TIMBER_QUEST_NAME,
                        UPDATED_GATHER_TIMBER_QUEST_TYPE,
                        true
                ));
    }

    @Test
    void synchronize_ShouldNotChangeOtherDefinitionsWhenOneQuestChanges() {
        // Arrange: initial YAML load
        Quest initialQuest = getQuest(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID);
        Quest unaffectedQuest = getQuest(DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID);
        QuestDefinitionRecord expectedUnchangedDefinition = definitionOf(unaffectedQuest);
        service.setQuests(initialQuest, unaffectedQuest);
        synchronizer.synchronize();

        // Arrange: only the timber quest changes in the next YAML load
        Quest changedQuest = getQuest(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID);
        changedQuest.setName(UPDATED_GATHER_TIMBER_QUEST_NAME);
        service.setQuests(changedQuest, getQuest(DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID));

        // Act
        synchronizer.synchronize();

        // Assert
        assertThat(repository.findByKey(DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID))
                .as("updating one definition must not alter another definition")
                .contains(expectedUnchangedDefinition);
    }

    @Test
    void synchronize_ShouldKeepDefinitionWhenItIsMissingFromLaterYamlLoads() {
        // Arrange: first YAML load contains the retired quest
        Quest retiredQuest = getQuest(DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID);
        QuestDefinitionRecord expectedDefinition = definitionOf(retiredQuest);
        service.setQuests(retiredQuest);
        synchronizer.synchronize();

        // Act: a later YAML load no longer contains the quest
        service.setQuests();
        synchronizer.synchronize();

        // Assert
        assertThat(repository.findByKey(DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID))
                .as("missing definitions must remain to preserve player history")
                .contains(expectedDefinition);
    }

    @Test
    void synchronize_DeleteDeprecated_ShouldUpsertLoadedQuestsThenDeleteDeprecatedDefinitions() {
        // Arrange
        Quest playableQuest = getQuest(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID);
        Quest deprecatedQuest = getQuest(DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID);
        service.setQuests(playableQuest, deprecatedQuest);

        // Act
        synchronizer.synchronize(QuestDefinitionCleanupMode.DELETE_DEPRECATED);

        // Assert
        assertThat(repository.findByKey(playableQuest.getId()))
                .as("playable definitions should still be synchronized before cleanup")
                .isPresent();
        assertThat(repository.findByKey(deprecatedQuest.getId()))
                .as("deprecated definitions should be removed after synchronization")
                .isEmpty();
    }

    @Test
    void synchronize_DeleteMissing_ShouldRemoveDefinitionsAbsentFromLoadedYamlSnapshot() {
        // Arrange
        Quest loadedQuest = getQuest(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID);
        repository.upsert(new QuestDefinitionRecord(
                MISSING_QUEST_KEY,
                "Removed Quest",
                QuestType.FARMING,
                false
        ));
        service.setQuests(loadedQuest);

        // Act
        synchronizer.synchronize(QuestDefinitionCleanupMode.DELETE_MISSING);

        // Assert
        assertThat(repository.findByKey(loadedQuest.getId()))
                .as("definitions present in YAML should remain")
                .isPresent();
        assertThat(repository.findByKey(MISSING_QUEST_KEY))
                .as("definitions missing from YAML should be removed")
                .isEmpty();
    }

    @Test
    void synchronize_DeleteMissing_ShouldKeepDefinitionsWhenNoYamlQuestsWereLoaded() {
        // Arrange
        QuestDefinitionRecord existingDefinition = new QuestDefinitionRecord(
                MISSING_QUEST_KEY,
                "Existing Quest",
                QuestType.FARMING,
                false
        );
        repository.upsert(existingDefinition);
        service.setQuests();

        // Act
        synchronizer.synchronize(QuestDefinitionCleanupMode.DELETE_MISSING);

        // Assert
        assertThat(repository.findByKey(MISSING_QUEST_KEY))
                .as("an empty YAML snapshot must never trigger destructive cleanup")
                .contains(existingDefinition);
    }

    @AfterEach
    void cleanUpDefinitions() {
        repository.deleteByKey(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID);
        repository.deleteByKey(DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID);
        repository.deleteByKey(DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID);
        repository.deleteByKey(MISSING_QUEST_KEY);
    }

    private Quest getQuest(String key) {
        return registry.loadValidatedQuests().stream()
                .filter(quest -> quest.getId().equals(key))
                .findFirst()
                .orElseThrow();
    }

    private QuestDefinitionRecord definitionOf(Quest quest) {
        return new QuestDefinitionRecord(
                quest.getId(),
                quest.getName(),
                quest.getQuestType(),
                quest.isDeprecated()
        );
    }

    private static final class MutableQuestService implements QuestService {

        private Map<String, Quest> quests = Map.of();

        void setQuests(Quest... quests) {
            this.quests = Arrays.stream(quests)
                    .collect(Collectors.toUnmodifiableMap(Quest::getId, Function.identity()));
        }

        @Override
        public Map<String, Quest> getAllQuests() {
            return Map.copyOf(quests);
        }

        @Override
        public Map<String, Quest> getPlayableQuests() {
            return Map.copyOf(quests.entrySet().stream()
                    .filter(x -> !x.getValue().isDeprecated())
                    .collect(Collectors.toUnmodifiableMap(
                            Map.Entry::getKey, Map.Entry::getValue)
                    ));
        }

        @Override
        public Quest getQuest(String key) {
            return quests.get(key);
        }

        @Override
        public Map<String, Quest> getDeprecatedQuests() {
            return Map.copyOf(quests.entrySet().stream()
                    .filter(x -> x.getValue().isDeprecated())
                    .collect(Collectors.toUnmodifiableMap(
                            Map.Entry::getKey, Map.Entry::getValue)
                    ));
        }

        @Override
        public Collection<Requirement> getRequirements(String key) {
            Quest quest = quests.get(key);
            return quest == null ? List.of() : List.copyOf(quest.getRequirements());
        }

        @Override
        public List<Quest> getEligibleOffers(String npcId) {
            return List.of();
        }

        @Override
        public List<Quest> getDeliveryQuests(String npcId) {
            return List.of();
        }
    }
}
