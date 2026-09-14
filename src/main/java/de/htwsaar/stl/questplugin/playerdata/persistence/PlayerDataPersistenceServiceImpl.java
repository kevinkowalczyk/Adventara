package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerDataPersistenceServiceImpl implements PlayerDataPersistenceService {

    private final QuestStatusPersistenceService statusPersistenceService;
    private final QuestProgressPersistenceService progressPersistenceService;
    private final SkillPersistenceService skillPersistenceService;

    private final PlayerDataCache playerDataCache;

    @Override
    public CompletableFuture<Void> load(UUID player) {
        return CompletableFuture.allOf(
                statusPersistenceService.loadPlayer(player),
                skillPersistenceService.loadPlayer(player),
                progressPersistenceService.loadPlayer(player)
        );
    }

    @Override
    public void saveDirtyPlayers() {
        playerDataCache.getDirtyPlayers()
                .forEach(this::save);
    }

    @Override
    public boolean save(UUID player) {
        long dirtyVersion = playerDataCache.getDirtyVersion(player);

        try {
            skillPersistenceService.savePlayer(player);
            progressPersistenceService.savePlayer(player);
            statusPersistenceService.savePlayer(player);

            playerDataCache.markClean(player, dirtyVersion);

            return true;
        } catch (Exception ex) {
            log.error("Could not save player data for {}",
                    player,
                    ex
            );

            return false;
        }
    }

    @Override
    public void remove(UUID player) {

        skillPersistenceService.unloadPlayer(player);
        progressPersistenceService.unloadPlayer(player);
        statusPersistenceService.unloadPlayer(player);

        playerDataCache.remove(player);
    }

    @Override
    public void saveAndRemove(UUID player) {

        if (!playerDataCache.isDirty(player)) {
            remove(player);
            return;
        }

        if (save(player)) {
            remove(player);
        }
    }
}