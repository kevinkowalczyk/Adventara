package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.integration;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import java.util.OptionalLong;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class QuestsDefinitionRepositoryIntegrationTest extends DatabaseIntegrationTest {

    private final static QuestId SUPPLIES_FOR_THE_WATCH_QUEST_KEY = QuestId.of("supplies_for_the_watch");
    private final static QuestId RETIRED_QUEST_KEY = QuestId.of("retired_quest");
    private final static QuestId MISSING_QUEST_KEY = QuestId.of("missing_quest");
    private final static QuestId NON_EXISTENT_KEY = QuestId.of("non_existent_key");

    @Autowired
    private QuestDefinitionRepository repository;

    @Test
    void upsert_ShouldPutCorrectQuestDefinitionRecord() {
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
    void findByKey_ShouldReturnEmptyDefinitionRecord_WhenNotFound() {
        QuestDefinitionRecord questDefinitionRecord = new QuestDefinitionRecord(
                SUPPLIES_FOR_THE_WATCH_QUEST_KEY,
                "Supplies for the Watch",
                QuestType.FARMING,
                false
        );

        // Act
        repository.upsert(questDefinitionRecord);

        // Assert
        assertThat(repository.findByKey(NON_EXISTENT_KEY))
                .as("non existent quest definition should return empty optional")
                .isEmpty();
    }

    @Test
    void findIdByKey_ShouldReturnId_WhenQuestDefinitionExists() {
        // Arrange
        QuestDefinitionRecord questDefinitionRecord = new QuestDefinitionRecord(
                SUPPLIES_FOR_THE_WATCH_QUEST_KEY,
                "Supplies for the Watch",
                QuestType.FARMING,
                false
        );

        OptionalLong insertedId = repository.upsert(questDefinitionRecord);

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
    void findIdByKey_ShouldReturnEmpty_WhenQuestDefinitionDoesNotExist() {
        // Arrange
        // No quest definition is inserted for NON_EXISTENT_KEY.

        // Act
        OptionalLong id = repository.findIdByKey(NON_EXISTENT_KEY);

        // Assert
        assertThat(id)
                .as("non existent quest definition should return empty id")
                .isEmpty();
    }

    @Test
    void deleteByKey_ShouldDeleteQuestDefinition_WhenQuestDefinitionExists() {
        // Arrange
        QuestDefinitionRecord questDefinitionRecord = new QuestDefinitionRecord(
                SUPPLIES_FOR_THE_WATCH_QUEST_KEY,
                "Supplies for the Watch",
                QuestType.FARMING,
                false
        );

        repository.upsert(questDefinitionRecord);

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
    void deleteByKey_ShouldDoNothing_WhenQuestDefinitionDoesNotExist() {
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

    @Test
    void upsert_ShouldUpdateExistingQuestDefinition_WhenQuestIdAlreadyExists() {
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

    @Test
    void deleteDeprecated_ShouldDeleteOnlyDeprecatedQuestDefinitions() {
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

    @Test
    void deleteMissingExcept_ShouldDeleteDefinitionsOutsideLoadedQuestIds() {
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
    void deleteMissingExcept_ShouldNotDeleteAnythingForEmptyLoadedQuestIds() {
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

    private QuestDefinitionRecord definition(QuestId questId, boolean deprecated) {
        return new QuestDefinitionRecord(
                questId,
                "Quest " + questId,
                QuestType.FARMING,
                deprecated
        );
    }
}
