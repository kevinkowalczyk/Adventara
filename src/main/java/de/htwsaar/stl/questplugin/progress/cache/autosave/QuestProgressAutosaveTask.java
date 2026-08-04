package de.htwsaar.stl.questplugin.progress.cache.autosave;

import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
public class QuestProgressAutosaveTask {

    private final QuestProgressService questProgressService;
    @Qualifier("progressExecutor")
    private final Executor dbExecutor;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void saveAll() {
        dbExecutor.execute(questProgressService::saveAll);
    }
}