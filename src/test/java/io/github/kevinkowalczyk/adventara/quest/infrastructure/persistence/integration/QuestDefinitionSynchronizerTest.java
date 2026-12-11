package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.integration;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.definition.registry.QuestRegistry;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionCleanupMode;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestsDefinitionRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Synchronizes simulated YAML loads into a fresh SQLite database, with no Spring. The loaded quests
 * come from the real registry over the village-story fixtures. See docs/testing.md.
 */
class QuestDefinitionSynchronizerTest {

    private static final String UPDATED_GATHER_TIMBER_QUEST_NAME = "Gather Timber for the Village Guard";
    private static final QuestType UPDATED_GATHER_TIMBER_QUEST_TYPE = QuestType.FIGHTING;
    private static final QuestId MISSING_QUEST_KEY = QuestId.of("missing_quest");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestsDefinitionRepositoryJooqImpl repository = new TestDaos(database).questDefinitions;
    private final List<Quest> yamlQuests = loadYamlQuests();

    private final MutableQuestCatalog service = new MutableQuestCatalog();
    private final QuestDefinitionSynchronizer synchronizer = new QuestDefinitionSynchronizer(service, repository);

    @Nested
    class Synchronize {

        @Test
        void upsertsTheLoadedQuestMetadata() {
            // Arrange
            Quest quest = getQuest(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID);
            service.setQuests(quest);

            // Act
            synchronizer.synchronize();

            // Assert
            assertThat(repository.findIdByKey(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID))
                    .as("synchronize should upsert quest metadata")
                    .isPresent();
        }

        @Test
        void updatesTheExistingDefinitionWhenTheQuestMetadataChanges() {
            // Arrange: first simulated YAML load
            service.setQuests(getQuest(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID));
            synchronizer.synchronize();

            long initialDatabaseId = repository.findIdByKey(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID)
                    .orElseThrow();

            // Arrange: second simulated YAML load with the same stable key
            Quest changedQuest = getQuest(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID).toBuilder()
                    .name(UPDATED_GATHER_TIMBER_QUEST_NAME)
                    .questType(UPDATED_GATHER_TIMBER_QUEST_TYPE)
                    .deprecated(true)
                    .build();
            service.setQuests(changedQuest);

            // Act
            synchronizer.synchronize();

            // Assert
            assertThat(repository.findIdByKey(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID))
                    .as("an update must retain the internal database identifier")
                    .hasValue(initialDatabaseId);

            assertThat(repository.findByKey(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID))
                    .as("synchronize should update all mutable quest metadata")
                    .contains(new QuestDefinitionRecord(
                            QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID,
                            UPDATED_GATHER_TIMBER_QUEST_NAME,
                            UPDATED_GATHER_TIMBER_QUEST_TYPE,
                            true
                    ));
        }

        @Test
        void doesNotChangeOtherDefinitionsWhenOneQuestChanges() {
            // Arrange: initial YAML load
            Quest initialQuest = getQuest(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID);
            Quest unaffectedQuest = getQuest(QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID);
            QuestDefinitionRecord expectedUnchangedDefinition = definitionOf(unaffectedQuest);
            service.setQuests(initialQuest, unaffectedQuest);
            synchronizer.synchronize();

            // Arrange: only the timber quest changes in the next YAML load
            Quest changedQuest = getQuest(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID).toBuilder()
                    .name(UPDATED_GATHER_TIMBER_QUEST_NAME)
                    .build();
            service.setQuests(changedQuest, getQuest(QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID));

            // Act
            synchronizer.synchronize();

            // Assert
            assertThat(repository.findByKey(QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID))
                    .as("updating one definition must not alter another definition")
                    .contains(expectedUnchangedDefinition);
        }

        @Test
        void keepsADefinitionThatIsMissingFromALaterYamlLoad() {
            // Arrange: first YAML load contains the retired quest
            Quest retiredQuest = getQuest(QuestDefinitionFixtures.RETIRED_ERRAND_QUEST_ID);
            QuestDefinitionRecord expectedDefinition = definitionOf(retiredQuest);
            service.setQuests(retiredQuest);
            synchronizer.synchronize();

            // Act: a later YAML load no longer contains the quest
            service.setQuests();
            synchronizer.synchronize();

            // Assert
            assertThat(repository.findByKey(QuestDefinitionFixtures.RETIRED_ERRAND_QUEST_ID))
                    .as("missing definitions must remain to preserve player history")
                    .contains(expectedDefinition);
        }
    }

    @Nested
    class DeleteDeprecated {

        @Test
        void upsertsTheLoadedQuestsThenDeletesTheDeprecatedDefinitions() {
            // Arrange
            Quest playableQuest = getQuest(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID);
            Quest deprecatedQuest = getQuest(QuestDefinitionFixtures.RETIRED_ERRAND_QUEST_ID);
            service.setQuests(playableQuest, deprecatedQuest);

            // Act
            synchronizer.synchronize(QuestDefinitionCleanupMode.DELETE_DEPRECATED);

            // Assert
            assertThat(repository.findByKey(playableQuest.id()))
                    .as("playable definitions should still be synchronized before cleanup")
                    .isPresent();
            assertThat(repository.findByKey(deprecatedQuest.id()))
                    .as("deprecated definitions should be removed after synchronization")
                    .isEmpty();
        }
    }

    @Nested
    class DeleteMissing {

        @Test
        void removesTheDefinitionsAbsentFromTheLoadedYamlSnapshot() {
            // Arrange
            Quest loadedQuest = getQuest(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID);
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
            assertThat(repository.findByKey(loadedQuest.id()))
                    .as("definitions present in YAML should remain")
                    .isPresent();
            assertThat(repository.findByKey(MISSING_QUEST_KEY))
                    .as("definitions missing from YAML should be removed")
                    .isEmpty();
        }

        @Test
        void keepsTheDefinitionsWhenNoYamlQuestsWereLoaded() {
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
    }

    private static List<Quest> loadYamlQuests() {
        QuestRegistry registry = QuestDefinitionFixtures.registry(QuestDefinitionFixtures.DAO_INTEGRATION_RESOURCES);
        return registry.loadValidatedQuests();
    }

    private Quest getQuest(QuestId key) {
        return yamlQuests.stream()
                .filter(quest -> quest.id().equals(key))
                .findFirst()
                .orElseThrow();
    }

    private static QuestDefinitionRecord definitionOf(Quest quest) {
        return new QuestDefinitionRecord(
                quest.id(),
                quest.name(),
                quest.questType(),
                quest.deprecated()
        );
    }

    private static final class MutableQuestCatalog implements QuestCatalogQuery {

        private Map<QuestId, Quest> quests = Map.of();

        void setQuests(Quest... quests) {
            this.quests = Arrays.stream(quests)
                    .collect(Collectors.toUnmodifiableMap(Quest::id, Function.identity()));
        }

        @Override
        public Map<QuestId, Quest> allQuests() {
            return quests;
        }

        @Override
        public Map<QuestId, Quest> playableQuests() {
            return quests.entrySet().stream()
                    .filter(entry -> !entry.getValue().deprecated())
                    .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
        }

        @Override
        public Optional<Quest> getQuest(QuestId key) {
            return Optional.ofNullable(quests.get(key));
        }
    }
}
