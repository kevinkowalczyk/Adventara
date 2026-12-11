package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In-memory achievement sources: one provider per requirement type, all backed by the same
 * progress table. Unknown keys report zero progress; reads are counted per key.
 */
public final class FakeAchievementSources {

    private final Map<AchievementProgressKey, Integer> progress = new HashMap<>();
    private final Map<AchievementProgressKey, RuntimeException> failures = new HashMap<>();
    private final Map<AchievementProgressKey, Integer> reads = new HashMap<>();

    public void set(AchievementProgressKey key, int value) {
        failures.remove(key);
        progress.put(key, value);
    }

    public void fail(AchievementProgressKey key, RuntimeException failure) {
        failures.put(key, failure);
    }

    public int reads(AchievementProgressKey key) {
        return reads.getOrDefault(key, 0);
    }

    public List<AchievementRequirementProvider> providers() {
        return Arrays.stream(AchievementRequirementType.values())
                .<AchievementRequirementProvider>map(Provider::new)
                .toList();
    }

    private int read(AchievementProgressKey key) {
        reads.merge(key, 1, Integer::sum);
        RuntimeException failure = failures.get(key);
        if (failure != null) {
            throw failure;
        }
        return progress.getOrDefault(key, 0);
    }

    private final class Provider implements AchievementRequirementProvider {
        private final AchievementRequirementType type;

        private Provider(AchievementRequirementType type) {
            this.type = type;
        }

        @Override
        public int getProgress(UUID playerId, AchievementProgressKey key) {
            return read(key);
        }

        @Override
        public AchievementRequirementType getSupportedType() {
            return type;
        }
    }
}
