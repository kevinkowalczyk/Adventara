package de.htwsaar.stl.questplugin.quests.database;

import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRecord;
import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRepository;
import de.htwsaar.stl.questplugin.quest.definition.QuestDefinitionSynchronizer;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuestDefinitionSynchronizerTest {

    private static final String QUEST_KEY = "forest_supplies";
    private static final String QUEST_NAME = "Forest Supplies";

    @Test
    void synchronize_ShouldUpsertLoadedQuestMetadata() {
        QuestService questService = mock(QuestService.class);
        QuestDefinitionRepository repository = mock(QuestDefinitionRepository.class);
        Quest quest = quest();
        when(questService.getPlayableQuests()).thenReturn(Map.of(QUEST_KEY, quest));

        new QuestDefinitionSynchronizer(questService, repository).synchronize();

        verify(repository).upsert(new QuestDefinitionRecord(
                QUEST_KEY,
                QUEST_NAME,
                QuestType.FARMING,
                false
        ));
    }

    private Quest quest() {
        Quest quest = new Quest();
        quest.setId(QUEST_KEY);
        quest.setName(QUEST_NAME);
        quest.setQuestType(QuestType.FARMING);
        return quest;
    }
}
