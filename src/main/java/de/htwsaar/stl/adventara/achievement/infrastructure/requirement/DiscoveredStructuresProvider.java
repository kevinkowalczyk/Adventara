package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.UUID;

/** Distinct (world, type, structure key) discoveries, optionally filtered by StructureType. */
@Component
@RequiredArgsConstructor
public class DiscoveredStructuresProvider implements AchievementRequirementProvider {
    private final PlayerDiscoveryCache discoveries;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.STRUCTURE_DISCOVERED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return Math.toIntExact(discoveries.getAll(player).values().stream().flatMap(java.util.Collection::stream)
                .filter(discovery -> requirement.getTarget().equals("*") || discovery.type().name().equals(requirement.getTarget())).count());
    }
}
