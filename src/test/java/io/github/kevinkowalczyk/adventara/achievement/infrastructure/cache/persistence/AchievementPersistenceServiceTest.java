package io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.database.AchievementDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AchievementPersistenceServiceTest {
    private final AchievementCache cache = new AchievementCache(new PlayerDataCache());
    private final AchievementDao dao = mock(AchievementDao.class);
    private final AchievementPersistenceService service = new AchievementPersistenceService(cache, dao, DatabaseWorkers.inline());

    @Nested
    class PrepareLoad {

        @Test
        void defersPublishingAndRetainsUnknownIds() {
            // Arrange
            UUID player = UUID.randomUUID();
            var stored = new AchievementSnapshot(Map.of("removed", Instant.parse("2026-10-05T00:00:00Z")), Map.of());
            when(dao.load(player)).thenReturn(stored);

            // Act
            var prepared = service.prepareLoad(player).join();

            // Assert
            assertThat(cache.snapshot(player)).isEqualTo(AchievementSnapshot.empty());

            // Act
            prepared.apply();

            // Assert
            assertThat(cache.snapshot(player)).isEqualTo(stored);

            // Act
            service.savePlayer(player);

            // Assert
            verify(dao).save(player, stored);

            // Act
            service.unloadPlayer(player);

            // Assert
            assertThat(cache.snapshot(player)).isEqualTo(AchievementSnapshot.empty());
        }

        @Test
        void propagatesFailureWithoutPublishingAnEmptySnapshot() {
            // Arrange
            UUID player = UUID.randomUUID();
            var stored = new AchievementSnapshot(Map.of("retained", Instant.now()), Map.of());
            cache.replace(player, stored);
            when(dao.load(player)).thenThrow(new IllegalStateException("DB unavailable"));

            // Act & Assert
            assertThatThrownBy(() -> service.prepareLoad(player).join()).hasCauseInstanceOf(IllegalStateException.class);
            assertThat(cache.snapshot(player)).isEqualTo(stored);
        }
    }
}
