package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.ActionStatisticTarget;
import de.htwsaar.stl.adventara.achievement.domain.model.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Eligible deaths attributed to a playerId by the existing kill publisher. Persisted cumulative
 * units per QuestTargetType or total (*).
 */
@Component
@RequiredArgsConstructor
public class KilledEntitiesProvider implements AchievementRequirementProvider {
    private final AchievementCache cache;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.ENTITY_KILLED;
    }

    @Override
    public int getProgress(UUID playerId, AchievementRequirement requirement) {
        return cache.withPlayer(playerId,
                state -> (int) Math.min(Integer.MAX_VALUE,
                        state.statistics().getOrDefault(
                                new AchievementStatisticKey(
                                        ActionStatisticType.ENTITY_KILLED,
                                        (ActionStatisticTarget) requirement.getTarget()),
                                0L)));
    }
}
