package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestsDefinitionRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.OptionalLong;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Repository test on real SQLite: a fresh, migrated database per test, no Spring. See docs/testing.md. */
class QuestsDefinitionRepositoryIntegrationTest {

    private static final QuestId SUPPLIES_FOR_THE_WATCH_QUEST_KEY = QuestId.of("supplies_for_the_watch");
    private static final QuestId RETIRED_QUEST_KEY = QuestId.of("retired_quest");
    private static final QuestId MISSING_QUEST_KEY = QuestId.of("missing_quest");
    private static final QuestId NON_EXISTENT_KEY = QuestId.of("non_existent_key");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestsDefinitionRepositoryJooqImpl repository = new TestDaos(database).questDefinitions;

    @Nested
    class Upsert {

        @Test
        void storesTheRecordAndReturnsItsId() {
            // Arrange
            QuestDefinitionRecord questDefinitionRecord = new QuestDefinitionRecord(
                    SUPPLIES_FOR_THE_WATCH_QUEST_KEY,
                    "Supplies for the Watch",
                    QuestType.FARMING,
                    false
            );

            // Act
            OptionalLong id = repository.upsert(questDefinitionRecord);

            // Assert
            assertThat(id)
                    .as("quest definition should have gotten an id")
                    .isPresent();

            assertThat(repository.findByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY))
                    .as("found quest definition should be equal to inserted definition")
                    .get()
                    .usingRecursiveComparison()
                    .isEqualTo(questDefinitionRecord);
        }

        @Test
        void updatesAnExistingDefinitionAndKeepsItsId() {
            // Arrange
            QuestDefinitionRecord original = new QuestDefinitionRecord(
                    SUPPLIES_FOR_THE_WATCH_QUEST_KEY,
                    "Supplies for the Watch",
                    QuestType.FARMING,
                    false
            );
            OptionalLong originalId = repository.upsert(original);

            QuestDefinitionRecord updated = new QuestDefinitionRecord(
                    SUPPLIES_FOR_THE_WATCH_QUEST_KEY,
                    "Updated Supplies for the Watch",
                    QuestType.FIGHTING,
                    true
            );

            // Act
            OptionalLong updatedId = repository.upsert(updated);

            // Assert
            assertThat(updatedId.getAsLong())
                    .as("upsert should return an id")
                    .isEqualTo(originalId.getAsLong());

            assertThat(repository.findByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY))
                    .as("quest definition should contain updated values")
                    .get()
                    .usingRecursiveComparison()
                    .isEqualTo(updated);
        }
    }

    @Nested
    class FindByKey {

        @Test
        void returnsAnEmptyOptionalForAnUnknownKey() {
            // Arrange
            repository.upsert(definition(SUPPLIES_FOR_THE_WATCH_QUEST_KEY, false));

            // Act
            var found = repository.findByKey(NON_EXISTENT_KEY);

            // Assert
            assertThat(found)
                    .as("non existent quest definition should return empty optional")
                    .isEmpty();
        }
    }

    @Nested
    class FindIdByKey {

        @Test
        void returnsTheIdOfAnExistingDefinition() {
            // Arrange
            OptionalLong insertedId = repository.upsert(definition(SUPPLIES_FOR_THE_WATCH_QUEST_KEY, false));
            assertThat(insertedId)
                    .as("quest definition should have gotten an id")
                    .isPresent();

            // Act
            OptionalLong id = repository.findIdByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY);

            // Assert
            assertThat(id.getAsLong())
                    .as("quest definition id should be found by quest key")
                    .isEqualTo(insertedId.getAsLong());
        }

        @Test
        void returnsEmptyForAnUnknownKey() {
            // Arrange
            // No quest definition is inserted for NON_EXISTENT_KEY.

            // Act
            OptionalLong id = repository.findIdByKey(NON_EXISTENT_KEY);

            // Assert
            assertThat(id)
                    .as("non existent quest definition should return empty id")
                    .isEmpty();
        }
    }

    @Nested
    class DeleteByKey {

        @Test
        void removesAnExistingDefinition() {
            // Arrange
            repository.upsert(definition(SUPPLIES_FOR_THE_WATCH_QUEST_KEY, false));
            assertThat(repository.findByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY))
                    .as("quest definition should exist before deletion")
                    .isPresent();

            // Act
            repository.deleteByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY);

            // Assert
            assertThat(repository.findByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY))
                    .as("quest definition should not exist after deletion")
                    .isEmpty();
        }

        @Test
        void doesNothingForAnUnknownKey() {
            // Arrange
            assertThat(repository.findByKey(NON_EXISTENT_KEY))
                    .as("quest definition should not exist before deletion")
                    .isEmpty();

            // Act
            repository.deleteByKey(NON_EXISTENT_KEY);

            // Assert
            assertThat(repository.findByKey(NON_EXISTENT_KEY))
                    .as("non existent quest definition should still not exist")
                    .isEmpty();
        }
    }

    @Nested
    class DeleteDeprecated {

        @Test
        void removesOnlyTheDeprecatedDefinitions() {
            // Arrange
            repository.upsert(definition(SUPPLIES_FOR_THE_WATCH_QUEST_KEY, false));
            repository.upsert(definition(RETIRED_QUEST_KEY, true));

            // Act
            int deletedDefinitions = repository.deleteDeprecated();

            // Assert
            assertThat(deletedDefinitions)
                    .as("one deprecated definition should be deleted")
                    .isEqualTo(1);
            assertThat(repository.findByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY))
                    .as("playable definitions should remain")
                    .isPresent();
            assertThat(repository.findByKey(RETIRED_QUEST_KEY))
                    .as("deprecated definitions should be deleted")
                    .isEmpty();
        }
    }

    @Nested
    class DeleteMissingExcept {

        @Test
        void removesTheDefinitionsOutsideTheLoadedQuestIds() {
            // Arrange
            repository.upsert(definition(SUPPLIES_FOR_THE_WATCH_QUEST_KEY, false));
            repository.upsert(definition(MISSING_QUEST_KEY, false));

            // Act
            int deletedDefinitions = repository.deleteMissingExcept(
                    Set.of(SUPPLIES_FOR_THE_WATCH_QUEST_KEY)
            );

            // Assert
            assertThat(deletedDefinitions)
                    .as("one definition absent from YAML should be deleted")
                    .isEqualTo(1);
            assertThat(repository.findByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY))
                    .as("loaded definitions should remain")
                    .isPresent();
            assertThat(repository.findByKey(MISSING_QUEST_KEY))
                    .as("definitions absent from the loaded set should be deleted")
                    .isEmpty();
        }

        @Test
        void deletesNothingForAnEmptyLoadedSet() {
            // Arrange
            repository.upsert(definition(SUPPLIES_FOR_THE_WATCH_QUEST_KEY, false));

            // Act
            int deletedDefinitions = repository.deleteMissingExcept(Set.of());

            // Assert
            assertThat(deletedDefinitions)
                    .as("an empty loaded set should never delete quest definitions")
                    .isZero();
            assertThat(repository.findByKey(SUPPLIES_FOR_THE_WATCH_QUEST_KEY))
                    .as("existing definitions should remain after rejected cleanup")
                    .isPresent();
        }
    }

    private static QuestDefinitionRecord definition(QuestId questId, boolean deprecated) {
        return new QuestDefinitionRecord(
                questId,
                "Quest " + questId,
                QuestType.FARMING,
                deprecated
        );
    }
}
