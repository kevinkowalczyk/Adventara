package de.htwsaar.stl.questplugin.status.cache.autosave;

import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class QuestStatusAutoSaveTask {

    private final QuestStatusService questStatusService;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void saveAll() {
        questStatusService.saveAll();
    }
}