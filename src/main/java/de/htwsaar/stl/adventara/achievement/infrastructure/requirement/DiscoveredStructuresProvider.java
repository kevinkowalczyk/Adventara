package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class DiscoveredStructuresProvider implements AchievementRequirementProvider {
    private final PlayerDiscoveryCache discoveries;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.STRUCTURE_DISCOVERED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return getDistinctIdentities(player, requirement).orElseThrow().size();
    }
    @Override public Optional<Set<String>> getDistinctIdentities(UUID player, AchievementRequirement requirement) {
        return Optional.of(discoveries.getAll(player).entrySet().stream()
                .flatMap(world -> world.getValue().stream()
                        .filter(discovery -> requirement.getTarget().equals("*") || discovery.type().name().equals(requirement.getTarget()))
                        .map(discovery -> world.getKey() + ":" + discovery.type().name() + ":" + discovery.structureKey()))
                .collect(Collectors.toSet()));
    }
}
