package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionControl;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** Records encounter lifecycle actions requested by Bukkit listeners. */
public final class RecordingEncounterSessionControl implements EncounterSessionControl {
    private final List<UUID> defeated = new ArrayList<>();
    private final List<Removed> removed = new ArrayList<>();
    private final List<UUID> stopped = new ArrayList<>();

    @Override
    public CompletionStage<Boolean> stop(UUID sessionId) {
        stopped.add(sessionId);
        return CompletableFuture.completedFuture(true);
    }

    @Override
    public void enemyDefeated(UUID entityId) {
        defeated.add(entityId);
    }

    @Override
    public void enemyRemoved(UUID entityId, String cause) {
        removed.add(new Removed(entityId, cause));
    }

    public List<UUID> defeated() {
        return List.copyOf(defeated);
    }

    public List<Removed> removed() {
        return List.copyOf(removed);
    }

    public List<UUID> stopped() {
        return List.copyOf(stopped);
    }

    public record Removed(UUID entityId, String cause) {}
}

