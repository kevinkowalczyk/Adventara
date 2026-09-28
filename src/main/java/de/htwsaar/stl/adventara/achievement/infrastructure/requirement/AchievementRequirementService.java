package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class AchievementRequirementService {

    private final Map<AchievementRequirementType, AchievementRequirementProvider> providers;

    public AchievementRequirementService(List<AchievementRequirementProvider> providers) {
        this.providers = providers.stream()
                .collect(Collectors.toMap(
                        AchievementRequirementProvider::getSupportedType,
                        Function.identity()
                ));
    }

    public int getProgress(UUID player, AchievementRequirement requirement) {
        AchievementRequirementProvider provider = providers.get(
                requirement.getType()
        );

        if (provider == null) {
            throw new IllegalArgumentException(
                    "No such AchievementRequirementProvider for type " + requirement.getType()
            );
        }

        return provider.getProgress(player, requirement);
    }

    public boolean isRequirementMet(UUID player, AchievementRequirement requirement) {
        return getProgress(player, requirement)
                >= requirement.getAmount();
    }
}