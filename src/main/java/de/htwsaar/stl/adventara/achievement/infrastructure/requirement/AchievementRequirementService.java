package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class AchievementRequirementService {
    private final Map<AchievementRequirementType, AchievementRequirementProvider> providers = new EnumMap<>(AchievementRequirementType.class);

    public AchievementRequirementService(List<AchievementRequirementProvider> providers, AchievementRegistry registry) {
        for (var provider : providers) {
            if (this.providers.putIfAbsent(provider.getSupportedType(), provider) != null)
                throw new IllegalArgumentException("Duplicate achievement provider: " + provider.getSupportedType());
        }
        for (String id : registry.getIds()) {
            var requirement = registry.getAchievement(id).orElseThrow().getRequirement();
            if (!this.providers.containsKey(requirement.getType()))
                throw new IllegalArgumentException("Achievement " + id + ".requirement.type has no provider: " + requirement.getType());
            try { requirement.getType().validateTarget(requirement.getTarget(), requirement.getAmount()); }
            catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Achievement " + id + ".requirement.target: " + exception.getMessage(), exception);
            }
        }
    }

    public int getProgress(UUID player, AchievementRequirement requirement) {
        var provider = providers.get(requirement.getType());
        if (provider == null) throw new IllegalArgumentException("No achievement provider: " + requirement.getType());
        return provider.getProgress(player, requirement);
    }

    public boolean isRequirementMet(UUID player, AchievementRequirement requirement) {
        return getProgress(player, requirement) >= requirement.getAmount();
    }
}
