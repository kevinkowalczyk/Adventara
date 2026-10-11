package de.htwsaar.stl.adventara.quest.application.service;

import de.htwsaar.stl.adventara.quest.application.port.QuestStatusRepository;
import de.htwsaar.stl.adventara.quest.application.port.QuestStatusStore;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusAdministration;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusInitializer;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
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
    private final QuestStatusStore store;
    private final QuestStatusRepository repository;
    private final QuestStatusWriter writer;

    @Override
    public void initializeMissing(UUID player) {
        Set<String> known = store.getAll(player).keySet();
        List<String> missing = catalog.playableQuests().keySet().stream()
                .filter(questKey -> !known.contains(questKey))
                .toList();

        if (missing.isEmpty()) {
            return;
        }

        repository.insertInitial(player, missing);
        missing.forEach(questKey -> store.put(player, questKey, QuestStatus.LOCKED));
    }

    @Override
    public boolean forceStatus(UUID player, String questKey, QuestStatus status) {
        if (catalog.getQuest(questKey).isEmpty()) {
            return false;
        }

        writer.write(player, questKey, status);
        return true;
    }
}
