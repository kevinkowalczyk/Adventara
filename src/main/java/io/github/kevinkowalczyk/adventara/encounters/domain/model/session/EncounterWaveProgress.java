package io.github.kevinkowalczyk.adventara.encounters.domain.model.session;

/** Wave numbers are one-based; delay is the rounded-up time until this wave starts spawning. */
public record EncounterWaveProgress(int number, int count, int totalEnemies,
                                    int delaySeconds, long secondsUntilSpawn) {}
