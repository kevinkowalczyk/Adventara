package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.ManualExecutor;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterPersistenceServiceTest {
    private final UUID player = UUID.randomUUID();
    private final UUID otherPlayer = UUID.randomUUID();
    private final PlayerDataCache dirty = new PlayerDataCache();
    private final EncounterCache cache = new EncounterCache(dirty);
    private final EncounterDao dao = mock(EncounterDao.class);
    private final ManualExecutor database = new ManualExecutor();
    private final EncounterPersistenceService service =
            new EncounterPersistenceService(cache, dao, DatabaseWorkers.inline());
    private final EncounterPersistenceService queuedService =
            new EncounterPersistenceService(cache, dao, DatabaseWorkers.manual(database));

    @Nested
    class PrepareLoad {

        @Test
        void usesTheDatabaseWorkerAndDefersCacheApplication() {
            // Arrange
            when(dao.readPlayerEncounters(player)).thenReturn(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.FAILED)));

            // Act
            var prepared = queuedService.prepareLoad(player);

            // Assert
            assertThat(prepared).isNotDone();
            verifyNoInteractions(dao);

            // Act
            database.runNext();

            // Assert
            assertThat(cache.getAll(player).statuses()).isEmpty();

            // Act
            prepared.join().apply();

            // Assert
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.FAILED);
            assertThat(dirty.isDirty(player)).isFalse();
        }

        @Test
        void propagatesReadFailureWithoutInventingDefaults() {
            // Arrange
            var failure = new DataAccessException("read failed");
            when(dao.readPlayerEncounters(player)).thenThrow(failure);

            // Act
            var prepared = service.prepareLoad(player);

            // Assert
            assertThatThrownBy(prepared::join).isInstanceOf(CompletionException.class)
                    .hasCause(failure);
            assertThat(cache.getAllCached()).isEmpty();
        }
    }

    @Nested
    class SavePlayer {

        @Test
        void persistsAStableSnapshotWhileNewChangesRemainDirty() {
            // Arrange
            cache.put(player, EncounterId.of("rescue"), EncounterStatus.FAILED);
            doAnswer(invocation -> {
                cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
                PlayerEncounterStatuses snapshot = invocation.getArgument(0);
                assertThat(snapshot.statuses()).containsEntry(EncounterId.of("rescue"), EncounterStatus.FAILED);
                return null;
            }).when(dao).savePlayer(any(PlayerEncounterStatuses.class));

            // Act
            service.savePlayer(player);

            // Assert
            verify(dao).savePlayer(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.FAILED)));
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
            assertThat(dirty.isDirty(player)).isTrue();
        }

        @Test
        void propagatesFailureAndRetainsCachedData() {
            // Arrange
            cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
            var failure = new DataAccessException("write failed");
            doThrow(failure).when(dao).savePlayer(any(PlayerEncounterStatuses.class));

            // Act & Assert
            assertThatThrownBy(() -> service.savePlayer(player)).isSameAs(failure);
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
            assertThat(dirty.isDirty(player)).isTrue();
        }
    }

    @Nested
    class SaveAll {

        @Test
        void attemptsOtherPlayersAndAggregatesFailures() {
            // Arrange
            cache.putAll(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.COMPLETED)));
            cache.putAll(new PlayerEncounterStatuses(otherPlayer, Map.of(EncounterId.of("guard"), EncounterStatus.FAILED)));
            var failure = new DataAccessException("write failed");
            doThrow(failure).when(dao).savePlayer(new PlayerEncounterStatuses(player, cache.getAll(player).statuses()));

            // Act & Assert
            assertThatThrownBy(service::saveAll).isInstanceOf(IllegalStateException.class)
                    .satisfies(error -> assertThat(error.getSuppressed()).containsExactly(failure));
            verify(dao).savePlayer(new PlayerEncounterStatuses(otherPlayer, Map.of(EncounterId.of("guard"), EncounterStatus.FAILED)));
            assertThat(cache.getAllCached()).hasSize(2);
        }

        @Test
        void persistsEveryCachedPlayer() {
            // Arrange
            cache.putAll(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.COMPLETED)));
            cache.putAll(new PlayerEncounterStatuses(otherPlayer, Map.of(EncounterId.of("guard"), EncounterStatus.FAILED)));

            // Act
            service.saveAll();

            // Assert
            verify(dao).savePlayer(new PlayerEncounterStatuses(player, cache.getAll(player).statuses()));
            verify(dao).savePlayer(new PlayerEncounterStatuses(otherPlayer, cache.getAll(otherPlayer).statuses()));
            assertThat(cache.getAllCached()).hasSize(2);
        }
    }

    @Nested
    class UnloadPlayer {

        @Test
        void removesOnlyTheRequestedCacheAndPreservesSharedDirtyState() {
            // Arrange
            cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
            cache.putAll(new PlayerEncounterStatuses(otherPlayer, Map.of(EncounterId.of("guard"), EncounterStatus.FAILED)));

            // Act
            service.unloadPlayer(player);
            service.unloadPlayer(player);

            // Assert
            assertThat(cache.getAll(player).statuses()).isEmpty();
            assertThat(cache.get(otherPlayer, EncounterId.of("guard"))).contains(EncounterStatus.FAILED);
            assertThat(dirty.isDirty(player)).isTrue();
            verifyNoInteractions(dao);
        }
    }

    @Nested
    class NullPlayers {

        @Test
        void areRejectedBeforeDatabaseAccess() {
            // Act & Assert
            assertThatThrownBy(() -> service.prepareLoad(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> service.savePlayer(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> service.unloadPlayer(null)).isInstanceOf(NullPointerException.class);
            verifyNoInteractions(dao);
        }
    }
}
