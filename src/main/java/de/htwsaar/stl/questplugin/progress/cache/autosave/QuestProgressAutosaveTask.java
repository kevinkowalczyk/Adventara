package de.htwsaar.stl.questplugin.progress.cache.autosave;

import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestProgressAutosaveTask {

    private final QuestProgressService questProgressService;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void saveAll() {
        questProgressService.saveAll();
    }
}