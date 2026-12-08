package io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCacheImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.database.AchievementDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AchievementPersistenceServiceTest {
    private final AchievementCacheImpl cache = new AchievementCacheImpl(new PlayerDataCacheImpl());
    private final AchievementDao dao = mock(AchievementDao.class);
    private final AchievementPersistenceService service = new AchievementPersistenceService(cache, dao, DatabaseWorkers.inline());

    @Test
    void prepareLoad_ShouldDeferPublishingAndRetainUnknownIds() {
        UUID player = UUID.randomUUID();
        var stored = new AchievementSnapshot(Map.of("removed", Instant.parse("2026-10-05T00:00:00Z")), Map.of());
        when(dao.load(player)).thenReturn(stored);

        var prepared = service.prepareLoad(player).join();
        assertThat(cache.snapshot(player)).isEqualTo(AchievementSnapshot.empty());
        prepared.apply();
        assertThat(cache.snapshot(player)).isEqualTo(stored);
        service.savePlayer(player);
        verify(dao).save(player, stored);
        service.unloadPlayer(player);
        assertThat(cache.snapshot(player)).isEqualTo(AchievementSnapshot.empty());
    }

    @Test
    void prepareLoad_ShouldPropagateFailureWithoutPublishingAnEmptySnapshot() {
        UUID player = UUID.randomUUID();
        var stored = new AchievementSnapshot(Map.of("retained", Instant.now()), Map.of());
        cache.replace(player, stored);
        when(dao.load(player)).thenThrow(new IllegalStateException("DB unavailable"));

        assertThatThrownBy(() -> service.prepareLoad(player).join()).hasCauseInstanceOf(IllegalStateException.class);
        assertThat(cache.snapshot(player)).isEqualTo(stored);
    }
}
