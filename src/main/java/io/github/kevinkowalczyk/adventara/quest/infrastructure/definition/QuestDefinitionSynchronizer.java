package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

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
@Slf4j
public class QuestDefinitionSynchronizer {

    private final QuestCatalogQuery questCatalog;
    private final QuestDefinitionRepository definitionRepository;

    /** Inserts new definitions and updates the metadata of existing ones without deleting data. */
    public void synchronize() {
        synchronize(QuestDefinitionCleanupMode.KEEP);
    }

    /**
     * Synchronizes the complete loaded YAML snapshot before optionally
     * removing definitions according to {@code cleanupMode}.
     */
    public void synchronize(QuestDefinitionCleanupMode cleanupMode) {
        Map<QuestId, Quest> loadedQuests = questCatalog.allQuests();
        loadedQuests.values().forEach(this::upsert);

        applyCleanup(cleanupMode, loadedQuests.keySet());
    }

    private void applyCleanup(QuestDefinitionCleanupMode cleanupMode, Set<QuestId> loadedQuestIds) {
        switch (cleanupMode) {
            case KEEP -> { }
            case DELETE_DEPRECATED -> logDeletedDefinitions(
                    definitionRepository.deleteDeprecated(),
                    "deprecated"
            );
            case DELETE_MISSING -> {
                if (loadedQuestIds.isEmpty()) {
                    log.error("Refusing to delete missing quest definitions because no YAML quests were loaded");
                    return;
                }

                logDeletedDefinitions(
                        definitionRepository.deleteMissingExcept(loadedQuestIds),
                        "missing"
                );
            }
        }
    }

    private void upsert(Quest quest) {
        definitionRepository.upsert(new QuestDefinitionRecord(
                quest.id(),
                quest.name(),
                quest.questType(),
                quest.deprecated()
        ));
    }

    private void logDeletedDefinitions(int deletedDefinitions, String reason) {
        if (deletedDefinitions > 0) {
            log.info("Deleted {} {} quest definitions", deletedDefinitions, reason);
        }
    }
}
