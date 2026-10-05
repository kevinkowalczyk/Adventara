package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class AchievementRequirementService {
    private final Map<AchievementRequirementType, AchievementRequirementProvider> providers =
            new EnumMap<>(AchievementRequirementType.class);

    public AchievementRequirementService(
            List<AchievementRequirementProvider> providers, AchievementRegistry registry) {
        for (AchievementRequirementProvider provider : providers) {
            if (this.providers.putIfAbsent(provider.getSupportedType(), provider) != null) {
                throw new IllegalArgumentException(
                        "Duplicate achievement provider: " + provider.getSupportedType());
            }
        }
        for (String achievementId : registry.getIds()) {
            AchievementRequirement requirement = registry.getAchievement(achievementId)
                    .orElseThrow().getRequirement();
            if (!this.providers.containsKey(requirement.getType())) {
                throw new IllegalArgumentException("Achievement " + achievementId
                        + ".requirement.type has no provider: " + requirement.getType());
            }
            try {
                this.providers.get(requirement.getType()).validateRequirement(requirement);
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException(
                        "Achievement " + achievementId + ".requirement: " + exception.getMessage(),
                        exception);
            }
        }
    }

    public int getProgress(UUID playerId, AchievementRequirement requirement) {
        AchievementRequirementProvider provider = providers.get(requirement.getType());
        if (provider == null) {
            throw new IllegalArgumentException("No achievement provider: " + requirement.getType());
        }
        return provider.getProgress(playerId, requirement);
    }

    public int getProgress(
            UUID playerId, AchievementRequirement requirement, Map<String, Integer> observations) {
        AchievementRequirementProvider provider = providers.get(requirement.getType());
        var identities = provider.getDistinctIdentities(playerId, requirement);
        if (identities.isPresent()) {
            Set<String> combined = new HashSet<>(identities.get());
            combined.addAll(observations.keySet());
            return combined.size();
        }
        return Math.max(provider.getProgress(playerId, requirement),
                observations.values().stream().mapToInt(Integer::intValue).max().orElse(0));
    }

    public boolean isRequirementMet(UUID playerId, AchievementRequirement requirement) {
        return getProgress(playerId, requirement) >= requirement.getAmount();
    }
}
