package de.htwsaar.stl.questplugin.quests.database.integration;

import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRecord;
import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRepository;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.OptionalLong;

import static org.assertj.core.api.Assertions.assertThat;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class QuestsDefinitionRepositoryIntegrationTest extends DatabaseIntegrationTest {

    private final static String SUPPLIES_FOR_THE_WATCH_QUEST_KEY = "supplies_for_the_watch";
    private final static String NON_EXISTENT_KEY = "non_existent_key";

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
    void upsert_ShouldUpdateExistingQuestDefinition_WhenQuestKeyAlreadyExists() {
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