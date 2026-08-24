package de.htwsaar.stl.questplugin.progress.cache.persistence;

import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
import de.htwsaar.stl.questplugin.progress.model.ProgressSnapshot;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestProgressPersistenceServiceImpl implements QuestProgressPersistenceService {

    private final QuestProgressDao progressDao;
    private final QuestProgressCache progressCache;

    @Override
    public void loadPlayer(UUID player) {
        Map<String, QuestProgress> progress = progressDao.getActiveQuestProgress(player);
        progressCache.putAll(player, progress);
    }

    @Override
    public void savePlayer(UUID player) {
        Map<String, QuestProgress> progresses = progressCache.getAll(player);
        progresses.forEach((name, progress) ->
                progressDao.saveQuestProgress(player, name, progress.snapshot())
        );
    }

    @Override
    public void saveAll() {
        progressCache.getAllCached().forEach((player, progressByQuest) ->
                progressByQuest.forEach((questName, progress) ->
                    progressDao.saveQuestProgress(player, questName, progress.snapshot()))
        );
    }

    @Override
    public void unloadPlayer(UUID player) {
        progressCache.remove(player);
    }
}