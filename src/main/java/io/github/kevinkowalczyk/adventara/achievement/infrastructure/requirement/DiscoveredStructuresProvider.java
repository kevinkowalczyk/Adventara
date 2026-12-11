package io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.DiscoveredStructureQuery;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Counts distinct structure discoveries read through {@link DiscoveredStructureQuery}.
 *
 * <p>The target is {@code AchievementTarget.Structure} for one structure type or
 * {@code AchievementTarget.All} for all supported types. Each distinct combination of
 * world UUID, structure type and structure key contributes one unit. Repeated visits do not
 * add progress. Values are derived from the cached discoveries, without a separate persisted
 * achievement counter.
 */
@Component
@RequiredArgsConstructor
public class DiscoveredStructuresProvider implements AchievementRequirementProvider {
    private final DiscoveredStructureQuery discoveries;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.STRUCTURE_DISCOVERED;
    }

    @Override
    public int getProgress(UUID playerId, AchievementProgressKey key) {
        return getDistinctIdentities(playerId, key).orElseThrow().size();
    }

    @Override
    public Optional<Set<String>> getDistinctIdentities(
            UUID playerId, AchievementProgressKey key) {
        var selectedType = switch (key.target()) {
            case AchievementTarget.All ignored -> null;
            case AchievementTarget.Structure structure -> structure.value();
            default -> throw new IllegalArgumentException("Not a structure measurement: " + key);
        };
        Set<String> discoveredStructureIds = discoveries.discoveriesOf(playerId).byWorld().entrySet().stream()
                .flatMap(world -> world.getValue().stream()
                        .filter(discovery -> selectedType == null
                                || discovery.type() == selectedType)
                        .map(discovery -> world.getKey() + ":" + discovery.type().name()
                                + ":" + discovery.structureKey()))
                .collect(Collectors.toSet());
        return Optional.of(discoveredStructureIds);
    }
}
