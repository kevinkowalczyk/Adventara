package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

class PlayerDataPersistenceServiceTest {

    private PlayerDataCache playerDataCache;
    private SkillPersistenceService skillPersistenceService;
    private PlayerDataPersistenceService persistenceService;

    @BeforeEach
    void setup() {
        QuestStatusPersistenceService statusPersistenceService = mock(QuestStatusPersistenceService.class);
        QuestProgressPersistenceService progressPersistenceService = mock(QuestProgressPersistenceService.class);
        skillPersistenceService = mock(SkillPersistenceService.class);
        playerDataCache = new PlayerDataCacheImpl();
        persistenceService = new PlayerDataPersistenceServiceImpl(
                statusPersistenceService,
                progressPersistenceService,
                skillPersistenceService,
                playerDataCache
        );
    }

    @Test
    void save_ShouldMarkPlayerClean_WhenDataDoesNotChangeDuringSave() {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);

        boolean saved = persistenceService.save(player);

        assertThat(saved).isTrue();
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    void save_ShouldKeepPlayerDirty_WhenDataChangesDuringSave() {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);

        doAnswer(invocation -> {
            playerDataCache.markDirty(player);
            return null;
        }).when(skillPersistenceService).savePlayer(player);

        boolean saved = persistenceService.save(player);

        assertThat(saved).isTrue();
        assertThat(playerDataCache.isDirty(player)).isTrue();
    }
}
