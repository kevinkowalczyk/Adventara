package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class EncounterCacheTest {
    private static final UUID PLAYER_ID =
            UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f3");
    private static final UUID OTHER_PLAYER_ID =
            UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f4");
    private static final String FARMER = "farmer_rescue";
    private static final String GUARD = "guard_rescue";
    private final PlayerDataCache playerDataCache = new PlayerDataCache();
    private final EncounterCache cache = new EncounterCache(playerDataCache);

    @Test
    void compareAndSet_ShouldChangeOnlyTheExpectedExistingValue() {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.INCOMPLETE,
                GUARD, EncounterStatus.FAILED)));
        // Act
        boolean updated = cache.compareAndSet(PLAYER_ID, FARMER,
                EncounterStatus.INCOMPLETE, EncounterStatus.COMPLETED);
        boolean stale = cache.compareAndSet(PLAYER_ID, FARMER,
                EncounterStatus.INCOMPLETE, EncounterStatus.FAILED);
        boolean equal = cache.compareAndSet(PLAYER_ID, FARMER,
                EncounterStatus.COMPLETED, EncounterStatus.COMPLETED);
        // Assert
        assertThat(updated).isTrue();
        assertThat(stale).isFalse();
        assertThat(equal).isFalse();
        assertThat(cache.get(PLAYER_ID, FARMER)).contains(EncounterStatus.COMPLETED);
        assertThat(cache.get(PLAYER_ID, GUARD)).contains(EncounterStatus.FAILED);
        assertThat(playerDataCache.getDirtyVersion(PLAYER_ID)).isEqualTo(1);
    }

    @Test
    void compareAndSet_ShouldNotCreateMissingEntriesOrRecreateRemovedPlayers() {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(GUARD, EncounterStatus.FAILED)));
        // Act
        boolean missingEncounter = cache.compareAndSet(PLAYER_ID, FARMER,
                EncounterStatus.INCOMPLETE, EncounterStatus.COMPLETED);
        cache.remove(PLAYER_ID).statuses();
        boolean removedPlayer = cache.compareAndSet(PLAYER_ID, GUARD,
                EncounterStatus.FAILED, EncounterStatus.COMPLETED);
        // Assert
        assertThat(missingEncounter).isFalse();
        assertThat(removedPlayer).isFalse();
        assertThat(cache.getAllCached()).isEmpty();
        assertThat(playerDataCache.getDirtyPlayers()).isEmpty();
    }

    @Test
    void compareAndSet_ShouldValidateInputsBeforeMutating() {
        // Arrange
        // Act / Assert
        assertThatThrownBy(() -> cache.compareAndSet(null, FARMER,
                EncounterStatus.INCOMPLETE, EncounterStatus.FAILED))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.compareAndSet(PLAYER_ID, null,
                EncounterStatus.INCOMPLETE, EncounterStatus.FAILED))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.compareAndSet(PLAYER_ID, " ",
                EncounterStatus.INCOMPLETE, EncounterStatus.FAILED))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cache.compareAndSet(PLAYER_ID, FARMER,
                null, EncounterStatus.FAILED)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.compareAndSet(PLAYER_ID, FARMER,
                EncounterStatus.INCOMPLETE, null)).isInstanceOf(NullPointerException.class);
        assertThat(cache.getAllCached()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(EncounterStatus.class)
    void put_ShouldStoreEveryStatusAndMarkPlayerDirty(EncounterStatus status) {
        // Arrange
        // Act
        cache.put(PLAYER_ID, FARMER, status);
        // Assert
        assertThat(cache.get(PLAYER_ID, FARMER)).contains(status);
        assertThat(playerDataCache.isDirty(PLAYER_ID)).isTrue();
    }

    @Test
    void put_ShouldKeepLoadedStatusCleanWhenValueIsUnchanged() {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.INCOMPLETE)));
        // Act
        cache.put(PLAYER_ID, FARMER, EncounterStatus.INCOMPLETE);
        // Assert
        assertThat(playerDataCache.isDirty(PLAYER_ID)).isFalse();
    }

    @Test
    void put_ShouldPreserveDirtyVersionWhenValueIsUnchanged() {
        // Arrange
        cache.put(PLAYER_ID, FARMER, EncounterStatus.FAILED);
        long dirtyVersion = playerDataCache.getDirtyVersion(PLAYER_ID);
        // Act
        cache.put(PLAYER_ID, FARMER, EncounterStatus.FAILED);
        // Assert
        assertThat(playerDataCache.getDirtyVersion(PLAYER_ID)).isEqualTo(dirtyVersion);
    }

    @Test
    void put_ShouldAdvanceDirtyVersionWhenValueChanges() {
        // Arrange
        cache.put(PLAYER_ID, FARMER, EncounterStatus.FAILED);
        long dirtyVersion = playerDataCache.getDirtyVersion(PLAYER_ID);
        // Act
        cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED);
        // Assert
        assertThat(playerDataCache.getDirtyVersion(PLAYER_ID)).isGreaterThan(dirtyVersion);
        assertThat(cache.get(PLAYER_ID, FARMER)).contains(EncounterStatus.COMPLETED);
    }

    @Test
    void putAll_ShouldFillMissingStatusesWithoutOverwritingChangesOrMarkingDirty() {
        // Arrange
        cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED);
        long dirtyVersion = playerDataCache.getDirtyVersion(PLAYER_ID);
        // Act
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.INCOMPLETE,
                GUARD, EncounterStatus.FAILED)));
        // Assert
        assertThat(cache.getAll(PLAYER_ID).statuses()).containsExactlyInAnyOrderEntriesOf(
                Map.of(FARMER, EncounterStatus.COMPLETED, GUARD, EncounterStatus.FAILED));
        assertThat(playerDataCache.getDirtyVersion(PLAYER_ID)).isEqualTo(dirtyVersion);
    }

    @Test
    void putAll_ShouldInitializeCleanDataAndDetachCallerMap() {
        // Arrange
        Map<String, EncounterStatus> loaded = new HashMap<>(
                Map.of(FARMER, EncounterStatus.INCOMPLETE));
        // Act
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, loaded));
        loaded.put(FARMER, EncounterStatus.COMPLETED);
        // Assert
        assertThat(cache.get(PLAYER_ID, FARMER)).contains(EncounterStatus.INCOMPLETE);
        assertThat(playerDataCache.isDirty(PLAYER_ID)).isFalse();
    }

    @Test
    void emptyLoadsAndUnknownReads_ShouldNotCreateCacheEntriesOrDefaultStatuses() {
        // Arrange
        // Act
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of()));
        // Assert
        assertThat(cache.get(PLAYER_ID, FARMER)).isEmpty();
        assertThat(cache.getAll(PLAYER_ID).statuses()).isEmpty();
        assertThat(cache.remove(PLAYER_ID).statuses()).isEmpty();
        assertThat(cache.getAllCached()).isEmpty();
        assertThat(playerDataCache.isDirty(PLAYER_ID)).isFalse();
    }

    @Test
    void put_ShouldKeepPlayersAndEncountersIndependent() {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(GUARD, EncounterStatus.FAILED)));
        cache.putAll(new PlayerEncounterStatuses(OTHER_PLAYER_ID, Map.of(FARMER, EncounterStatus.FAILED)));
        // Act
        cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED);
        // Assert
        assertThat(cache.getAll(PLAYER_ID).statuses()).containsExactlyInAnyOrderEntriesOf(
                Map.of(GUARD, EncounterStatus.FAILED, FARMER, EncounterStatus.COMPLETED));
        assertThat(cache.getAll(OTHER_PLAYER_ID).statuses())
                .containsExactlyEntriesOf(Map.of(FARMER, EncounterStatus.FAILED));
        assertThat(cache.get(PLAYER_ID, "missing")).isEmpty();
        assertThat(playerDataCache.isDirty(OTHER_PLAYER_ID)).isFalse();
    }

    @Test
    void snapshots_ShouldBeImmutableAndUnaffectedByLaterMutations() {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.INCOMPLETE)));
        cache.putAll(new PlayerEncounterStatuses(OTHER_PLAYER_ID, Map.of(GUARD, EncounterStatus.FAILED)));
        // Act
        Map<String, EncounterStatus> playerSnapshot = cache.getAll(PLAYER_ID).statuses();
        List<PlayerEncounterStatuses> allSnapshot = cache.getAllCached();
        cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED);
        cache.remove(OTHER_PLAYER_ID).statuses();
        // Assert
        assertThat(playerSnapshot).containsExactlyEntriesOf(
                Map.of(FARMER, EncounterStatus.INCOMPLETE));
        assertThat(allSnapshot).containsExactlyInAnyOrder(
                new PlayerEncounterStatuses(PLAYER_ID, playerSnapshot),
                new PlayerEncounterStatuses(OTHER_PLAYER_ID, Map.of(GUARD, EncounterStatus.FAILED)));
        assertThatThrownBy(playerSnapshot::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(allSnapshot::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> allSnapshot.stream()
                .filter(snapshot -> snapshot.player().equals(OTHER_PLAYER_ID))
                .findFirst().orElseThrow().statuses().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void remove_ShouldReturnSnapshotBeIdempotentAndPreserveSharedDirtyState() {
        // Arrange
        cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED);
        cache.putAll(new PlayerEncounterStatuses(OTHER_PLAYER_ID, Map.of(GUARD, EncounterStatus.FAILED)));
        long dirtyVersion = playerDataCache.getDirtyVersion(PLAYER_ID);
        // Act
        Map<String, EncounterStatus> removed = cache.remove(PLAYER_ID).statuses();
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.INCOMPLETE)));
        cache.remove(PLAYER_ID).statuses();
        Map<String, EncounterStatus> repeatedRemoval = cache.remove(PLAYER_ID).statuses();
        // Assert
        assertThat(removed).containsExactlyEntriesOf(Map.of(FARMER, EncounterStatus.COMPLETED));
        assertThatThrownBy(removed::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(cache.getAll(OTHER_PLAYER_ID).statuses()).containsEntry(GUARD, EncounterStatus.FAILED);
        assertThat(playerDataCache.getDirtyVersion(PLAYER_ID)).isEqualTo(dirtyVersion);
        assertThat(repeatedRemoval).isEmpty();
        assertThat(cache.getAllCached()).extracting(PlayerEncounterStatuses::player).containsExactly(OTHER_PLAYER_ID);
    }

    @Test
    void markDirty_ShouldDelegateWithoutCreatingStatusData() {
        // Arrange
        // Act
        cache.markDirty(PLAYER_ID);
        // Assert
        assertThat(playerDataCache.isDirty(PLAYER_ID)).isTrue();
        assertThat(cache.getAllCached()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t\n"})
    void invalidKeys_ShouldBeRejectedWithoutPartialMutation(String key) {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED)));
        Map<String, EncounterStatus> invalidLoad = Map.of(
                GUARD, EncounterStatus.FAILED, key, EncounterStatus.INCOMPLETE);
        // Act / Assert
        assertThatThrownBy(() -> cache.put(PLAYER_ID, key, EncounterStatus.FAILED))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cache.get(PLAYER_ID, key))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, invalidLoad)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(cache.getAll(PLAYER_ID).statuses())
                .containsExactlyEntriesOf(Map.of(FARMER, EncounterStatus.COMPLETED));
        assertThat(playerDataCache.isDirty(PLAYER_ID)).isFalse();
    }

    @Test
    void nullArguments_ShouldBeRejectedWithoutMutation() {
        // Arrange
        Map<String, EncounterStatus> nullKey = new HashMap<>();
        nullKey.put(null, EncounterStatus.FAILED);
        Map<String, EncounterStatus> nullValue = new HashMap<>();
        nullValue.put(GUARD, EncounterStatus.FAILED);
        nullValue.put(FARMER, null);
        // Act / Assert
        assertThatThrownBy(() -> cache.put(null, FARMER, EncounterStatus.FAILED))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.put(PLAYER_ID, null, EncounterStatus.FAILED))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.put(PLAYER_ID, FARMER, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.putAll(new PlayerEncounterStatuses(null, Map.of())))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, null)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, nullKey)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, nullValue)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.get(null, FARMER)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.get(PLAYER_ID, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.getAll(null).statuses()).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.remove(null).statuses()).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> cache.markDirty(null)).isInstanceOf(NullPointerException.class);
        assertThat(cache.getAllCached()).isEmpty();
        assertThat(playerDataCache.getDirtyPlayers()).isEmpty();
    }

    @Test
    void concurrentWrites_ShouldPreserveDifferentEncountersForSamePlayer() throws Exception {
        // Arrange
        int count = 100;
        // Act
        ConcurrentTestActions.runConcurrently(
                () -> {
                    for (int index = 0; index < count; index++) {
                        cache.put(PLAYER_ID, "farmer_" + index, EncounterStatus.COMPLETED);
                    }
                },
                () -> {
                    for (int index = 0; index < count; index++) {
                        cache.put(PLAYER_ID, "guard_" + index, EncounterStatus.FAILED);
                    }
                });
        // Assert
        assertThat(cache.getAll(PLAYER_ID).statuses()).hasSize(count * 2);
        for (int index = 0; index < count; index++) {
            assertThat(cache.get(PLAYER_ID, "farmer_" + index)).contains(EncounterStatus.COMPLETED);
            assertThat(cache.get(PLAYER_ID, "guard_" + index)).contains(EncounterStatus.FAILED);
        }
    }

    @Test
    void concurrentLoadAndChange_ShouldAlwaysPreserveChangedStatus() throws Exception {
        // Arrange
        // Act
        ConcurrentTestActions.runConcurrently(
                () -> cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.INCOMPLETE,
                        GUARD, EncounterStatus.FAILED))),
                () -> cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED));
        // Assert
        assertThat(cache.getAll(PLAYER_ID).statuses()).containsExactlyInAnyOrderEntriesOf(
                Map.of(FARMER, EncounterStatus.COMPLETED, GUARD, EncounterStatus.FAILED));
        assertThat(playerDataCache.getDirtyVersion(PLAYER_ID)).isEqualTo(1);
    }

    @Test
    void concurrentIdenticalChanges_ShouldMarkDirtyOnlyOnce() throws Exception {
        // Arrange
        // Act
        ConcurrentTestActions.runConcurrently(
                () -> cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED),
                () -> cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED),
                () -> cache.put(PLAYER_ID, FARMER, EncounterStatus.COMPLETED));
        // Assert
        assertThat(playerDataCache.getDirtyVersion(PLAYER_ID)).isEqualTo(1);
        assertThat(cache.getAll(PLAYER_ID).statuses()).hasSize(1);
    }

    @Test
    void concurrentRemovalAndLoad_ShouldNotLeavePartiallyLoadedPlayer() throws Exception {
        // Arrange
        Map<String, EncounterStatus> loaded =
                Map.of(FARMER, EncounterStatus.COMPLETED, GUARD, EncounterStatus.FAILED);
        cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, loaded));
        AtomicReference<Map<String, EncounterStatus>> removed = new AtomicReference<>();
        // Act
        ConcurrentTestActions.runConcurrently(
                () -> removed.set(cache.remove(PLAYER_ID).statuses()),
                () -> cache.putAll(new PlayerEncounterStatuses(PLAYER_ID, loaded)),
                () -> {
                    for (int index = 0; index < 100; index++) {
                        Map<String, EncounterStatus> snapshot = cache.getAll(PLAYER_ID).statuses();
                        assertThat(snapshot).isIn(Map.of(), loaded);
                        cache.getAllCached().forEach(cached ->
                                assertThat(cached.statuses()).isEqualTo(loaded));
                    }
                });
        // Assert
        assertThat(removed.get()).isEqualTo(loaded);
        assertThat(cache.getAll(PLAYER_ID).statuses()).isIn(Map.of(), loaded);
        assertThat(playerDataCache.isDirty(PLAYER_ID)).isFalse();
    }
}
