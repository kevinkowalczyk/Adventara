package io.github.kevinkowalczyk.adventara.achievement.application.service;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementPlayerState;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Reads canonical measurements and reconciles source facts observed during player loading. */
@Component
class AchievementSourceProgress {
    private final Map<AchievementRequirementType, AchievementRequirementProvider> providers =
            new EnumMap<>(AchievementRequirementType.class);

    public AchievementSourceProgress(
            List<AchievementRequirementProvider> providers
    ) {
        for (AchievementRequirementProvider provider : providers) {
            if (this.providers.putIfAbsent(provider.getSupportedType(), provider) != null) {
                throw new IllegalArgumentException(
                        "Duplicate achievement provider: " + provider.getSupportedType());
            }
        }
    }

    /**
     * Reads the player's progress for a key, reconciling observations made while loading.
     * Callers hold the player's coordination boundary and pass the live state.
     *
     * @param playerId player whose canonical source state is read
     * @param state live player state providing the observations
     * @param key source and target to measure
     * @return nonnegative progress
     * @throws RuntimeException if the source cannot be read
     */
    int read(UUID playerId, AchievementPlayerState state, AchievementProgressKey key) {
        Map<String, Integer> observations = state.observations().getOrDefault(key, Map.of());
        int progress = observations.isEmpty()
                ? getProgress(playerId, key)
                : getProgress(playerId, key, observations);
        return Math.max(0, progress);
    }

    /**
     * Reads one source measurement without interpreting an achievement threshold.
     *
     * @param playerId player whose canonical source state is read
     * @param key source and target to measure independently of any requirement
     * @return current source count, skill level or cumulative eligible action count
     * @throws IllegalArgumentException if no provider supports the key's source
     * @throws RuntimeException if the source cannot be read
     */
    int getProgress(UUID playerId, AchievementProgressKey key) {
        return providerFor(key).getProgress(playerId, key);
    }

    /**
     * Combines canonical source state with facts that overlapped asynchronous player loading.
     * Distinct sources use the union of identities; levels use the maximum observed value.
     *
     * @param playerId player whose canonical source state is read
     * @param key source and target whose canonical and observed progress are reconciled
     * @param observations stable source identities mapped to observed counts or levels
     * @return combined distinct count or greatest known source value
     * @throws IllegalArgumentException if no provider supports the key's source
     * @throws RuntimeException if the source cannot be read
     */
    int getProgress(
            UUID playerId,
            AchievementProgressKey key,
            Map<String, Integer> observations
    ) {
        AchievementRequirementProvider provider = providerFor(key);
        var identities = provider.getDistinctIdentities(playerId, key);

        if (identities.isPresent()) {
            Set<String> combined = new HashSet<>(identities.get());
            combined.addAll(observations.keySet());
            return combined.size();
        }

        return Math.max(provider.getProgress(playerId, key),
                observations.values().stream().mapToInt(Integer::intValue).max().orElse(0));
    }

    private AchievementRequirementProvider providerFor(AchievementProgressKey key) {
        AchievementRequirementProvider provider = providers.get(key.type());
        if (provider == null) {
            throw new IllegalArgumentException("No achievement provider: " + key.type());
        }
        return provider;
    }
}
