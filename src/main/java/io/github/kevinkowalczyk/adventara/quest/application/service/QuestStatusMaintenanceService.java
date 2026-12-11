package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusRepository;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusAdministration;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Status writes outside the quest lifecycle: login initialisation and admin overrides. */
@Service
@RequiredArgsConstructor
public class QuestStatusMaintenanceService implements QuestStatusInitializer, QuestStatusAdministration {

    private final QuestCatalogQuery catalog;
    private final QuestLogRepository logs;
    private final QuestStatusRepository repository;
    private final QuestStatusWriter writer;

    @Override
    public void initializeMissing(UUID player) {
        Set<QuestId> known = logs.find(player)
                .map(log -> log.snapshot().statuses().keySet())
                .orElseGet(Set::of);
        List<QuestId> missing = catalog.playableQuests().keySet().stream()
                .filter(questId -> !known.contains(questId))
                .toList();

        if (missing.isEmpty()) {
            return;
        }

        repository.insertInitial(player, missing);
        QuestLog log = logs.of(player);
        if (!log.addMissing(missing).isEmpty()) {
            logs.changed(log);
        }
    }

    @Override
    public boolean forceStatus(UUID player, QuestId questId, QuestStatus status) {
        if (catalog.getQuest(questId).isEmpty()) {
            return false;
        }

        writer.write(player, questId, status);
        return true;
    }
}
