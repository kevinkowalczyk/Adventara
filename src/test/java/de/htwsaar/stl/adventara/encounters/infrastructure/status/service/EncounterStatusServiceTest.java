package de.htwsaar.stl.adventara.encounters.infrastructure.status.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.htwsaar.stl.adventara.encounters.domain.events.EncounterStatusUpdatedEvent;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStatusService;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.EncounterCache;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.EncounterCacheImpl;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.testsupport.ConcurrentTestActions;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

public class EncounterStatusServiceTest {
    private final UUID player = UUID.randomUUID();
    private final UUID otherPlayer = UUID.randomUUID();
    private final PlayerDataCache dirty = new PlayerDataCacheImpl();
    private final EncounterCache cache = new EncounterCacheImpl(dirty);
    private final EventBus events = new EventBus();
    private final EncounterStatusService service = new EncounterStatusServiceImpl(cache, new GreenrobotDomainEventPublisher(events));
    private final Queue<EncounterStatusUpdatedEvent> updates = new ConcurrentLinkedQueue<>();

    @BeforeEach
    void setUp() {
        events.register(this);
    }

    static Stream<Arguments> transitions() {
        return Stream.of(EncounterStatus.values()).flatMap(previous ->
                Stream.of(EncounterStatus.values()).map(next -> Arguments.of(previous, next,
                        previous != next)));
    }

    @ParameterizedTest
    @MethodSource("transitions")
    void compareAndSetStatus_ShouldCommitMatchingChangesWithoutApplyingLifecycleRules(
            EncounterStatus previous, EncounterStatus next, boolean allowed) {
        // Arrange
        cache.putAll(player, Map.of("rescue", previous));
        // Act
        boolean changed = service.compareAndSetStatus(player, "rescue", previous, next);
        // Assert
        assertThat(changed).isEqualTo(allowed);
        assertThat(cache.get(player, "rescue")).contains(allowed ? next : previous);
        assertThat(dirty.isDirty(player)).isEqualTo(allowed);
        if (allowed) {
            assertThat(updates).containsExactly(
                    new EncounterStatusUpdatedEvent(player, "rescue", previous, next));
        } else {
            assertThat(updates).isEmpty();
        }
    }

    @Test
    void reads_ShouldReturnImmutableSnapshotsWithoutChangingData() {
        // Arrange
        cache.putAll(player, Map.of("rescue", EncounterStatus.COMPLETED,
                "guard", EncounterStatus.FAILED));
        cache.putAll(otherPlayer, Map.of("rescue", EncounterStatus.INCOMPLETE));
        // Act
        var snapshot = service.getAllFor(player);
        var failed = service.getEncountersWithStatus(player, EncounterStatus.FAILED);
        var rescue = service.getEncounterStatus(player, "rescue");
        cache.putAll(player, Map.of("later", EncounterStatus.FAILED));
        // Assert
        assertThat(snapshot).containsExactlyInAnyOrderEntriesOf(
                Map.of("rescue", EncounterStatus.COMPLETED, "guard", EncounterStatus.FAILED));
        assertThat(failed).containsExactly("guard");
        assertThat(rescue).contains(EncounterStatus.COMPLETED);
        assertThat(service.getEncountersWithStatus(player, EncounterStatus.INCOMPLETE)).isEmpty();
        assertThatThrownBy(snapshot::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(failed::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(dirty.getDirtyPlayers()).isEmpty();
        assertThat(updates).isEmpty();
    }

    @Test
    void missingStatus_ShouldRemainMissingWithoutCreatingCacheEntries() {
        // Arrange
        cache.putAll(otherPlayer, Map.of("rescue", EncounterStatus.INCOMPLETE));
        // Act
        boolean changed = service.compareAndSetStatus(player, "rescue", EncounterStatus.INCOMPLETE,
                EncounterStatus.COMPLETED);
        // Assert
        assertThat(changed).isFalse();
        assertThat(service.getEncounterStatus(player, "rescue")).isEmpty();
        assertThat(service.getAllFor(player)).isEmpty();
        assertThat(service.getEncountersWithStatus(player, EncounterStatus.FAILED)).isEmpty();
        assertThat(cache.getAllCached()).containsOnlyKeys(otherPlayer);
        assertThat(updates).isEmpty();
        assertThat(dirty.getDirtyPlayers()).isEmpty();
    }

    @Test
    void compareAndSetStatus_ShouldKeepOtherPlayersAndDefinitionsUnchanged() {
        // Arrange
        cache.putAll(player, Map.of("rescue", EncounterStatus.INCOMPLETE,
                "guard", EncounterStatus.INCOMPLETE));
        cache.putAll(otherPlayer, Map.of("rescue", EncounterStatus.FAILED));
        // Act
        service.compareAndSetStatus(player, "rescue", EncounterStatus.INCOMPLETE,
                EncounterStatus.COMPLETED);
        // Assert
        assertThat(cache.get(player, "guard")).contains(EncounterStatus.INCOMPLETE);
        assertThat(cache.get(otherPlayer, "rescue")).contains(EncounterStatus.FAILED);
        assertThat(dirty.getDirtyPlayers()).containsExactly(player);
    }

    @Test
    void concurrentCompletion_ShouldCommitAndNotifyOnlyOnce() throws Exception {
        // Arrange
        cache.putAll(player, Map.of("rescue", EncounterStatus.INCOMPLETE));
        // Act
        ConcurrentTestActions.runConcurrently(
                () -> service.compareAndSetStatus(player, "rescue", EncounterStatus.INCOMPLETE,
                        EncounterStatus.COMPLETED),
                () -> service.compareAndSetStatus(player, "rescue", EncounterStatus.INCOMPLETE,
                        EncounterStatus.COMPLETED),
                () -> service.compareAndSetStatus(player, "rescue", EncounterStatus.INCOMPLETE,
                        EncounterStatus.COMPLETED));
        // Assert
        assertThat(service.getEncounterStatus(player, "rescue")).contains(EncounterStatus.COMPLETED);
        assertThat(updates).hasSize(1);
        assertThat(dirty.getDirtyVersion(player)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t\n"})
    void blankKeys_ShouldBeRejectedWithoutChangingData(String key) {
        // Arrange
        // Act / Assert
        assertThatThrownBy(() -> service.getEncounterStatus(player, key))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.compareAndSetStatus(player, key, EncounterStatus.INCOMPLETE,
                EncounterStatus.FAILED))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(cache.getAllCached()).isEmpty();
        assertThat(updates).isEmpty();
    }

    @Test
    void nullArguments_ShouldBeRejectedWithoutChanges() {
        // Arrange
        // Act / Assert
        assertThatThrownBy(() -> service.getEncounterStatus(null, "rescue"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.getEncounterStatus(player, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.getAllFor(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.getEncountersWithStatus(null, EncounterStatus.FAILED))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.getEncountersWithStatus(player, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.compareAndSetStatus(null, "rescue", EncounterStatus.INCOMPLETE,
                EncounterStatus.FAILED))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.compareAndSetStatus(player, null, EncounterStatus.INCOMPLETE,
                EncounterStatus.FAILED))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.compareAndSetStatus(player, "rescue",
                EncounterStatus.INCOMPLETE, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.compareAndSetStatus(player, "rescue",
                null, EncounterStatus.FAILED))
                .isInstanceOf(NullPointerException.class);
        assertThat(updates).isEmpty();
        assertThat(cache.getAllCached()).isEmpty();
    }

    @Test
    void staleExpectedStatus_ShouldNotOverwriteOrNotify() {
        // Arrange
        cache.putAll(player, Map.of("rescue", EncounterStatus.FAILED));
        // Act
        boolean changed = service.compareAndSetStatus(player, "rescue",
                EncounterStatus.INCOMPLETE, EncounterStatus.COMPLETED);
        // Assert
        assertThat(changed).isFalse();
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.FAILED);
        assertThat(updates).isEmpty();
        assertThat(dirty.getDirtyPlayers()).isEmpty();
    }

    @Subscribe
    public void onStatusUpdated(EncounterStatusUpdatedEvent event) {
        updates.add(event);
    }
}
