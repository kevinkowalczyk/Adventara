package de.htwsaar.stl.questplugin.quest.definition;

import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRecord;
import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRepository;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Synchronizes the currently loaded YAML quest definitions with the database
 * registry used by the player-status and progress foreign keys.
 *
 * <p>The synchronization is deliberately invoked after Flyway has migrated
 * the database. Definitions that disappeared from the YAML files are not
 * deleted automatically, because doing so would cascade into player history.</p>
 */
@Component
@RequiredArgsConstructor
public class QuestDefinitionSynchronizer {

    private final QuestService questService;
    private final QuestDefinitionRepository definitionRepository;

    /** Inserts new definitions and updates the metadata of existing ones. */
    public void synchronize() {
        questService.getPlayableQuests().values().forEach(this::upsert);
    }

    private void upsert(Quest quest) {
        definitionRepository.upsert(new QuestDefinitionRecord(
                quest.getId(),
                quest.getName(),
                quest.getQuestType(),
                quest.isDeprecated()
        ));
    }
}
