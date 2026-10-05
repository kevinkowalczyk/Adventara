package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Reads canonical measurements and reconciles source facts observed during player loading. */
@Component
public class AchievementRequirementService {
    private final Map<AchievementRequirementType, AchievementRequirementProvider> providers =
            new EnumMap<>(AchievementRequirementType.class);

    public AchievementRequirementService(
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
     * Reads one source measurement without interpreting an achievement threshold.
     *
     * @param playerId player whose canonical source state is read
     * @param key source and target to measure independently of any requirement
     * @return current source count, skill level or cumulative eligible action count
     * @throws IllegalArgumentException if no provider supports the key's source
     * @throws RuntimeException if the source cannot be read
     */
    public int getProgress(UUID playerId, AchievementProgressKey key) {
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
    public int getProgress(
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
