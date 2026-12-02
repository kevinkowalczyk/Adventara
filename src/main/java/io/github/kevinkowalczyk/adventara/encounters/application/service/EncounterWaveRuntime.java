package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterEnemy;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterWave;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Each wave has independent gates, so stopping cannot accidentally wait on an earlier wave. */
final class EncounterWaveRuntime {
    final int index;
    final EncounterWave definition;
    final int totalEnemies;
    final CompletableFuture<Void> delayElapsed = new CompletableFuture<>();
    final CompletableFuture<Void> spawningSettled = new CompletableFuture<>();
    private final long spawnAtNanos;

    EncounterWaveRuntime(int index, EncounterWave definition) {
        this.index = index;
        this.definition = definition;
        totalEnemies = definition.enemies().stream().mapToInt(EncounterEnemy::amount).sum();
        spawnAtNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(definition.delaySeconds());
    }

    long secondsUntilSpawn() {
        long remaining = spawnAtNanos - System.nanoTime();
        return delayElapsed.isDone() || remaining <= 0
                ? 0 : 1 + (remaining - 1) / TimeUnit.SECONDS.toNanos(1);
    }
}
