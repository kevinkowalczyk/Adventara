package de.htwsaar.stl.questplugin.status.cache.autosave;

import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class QuestStatusAutoSaveTask {

    private final QuestStatusPersistenceService persistenceService;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void saveAll() {
        persistenceService.saveAll();
    }
}