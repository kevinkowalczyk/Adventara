package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.ActionStatisticTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Reads cumulative player-attributed kill counts from {@link AchievementCache}.
 *
 * <p>The target is {@code AchievementTarget.Entity} for one creature classification,
 * or {@code AchievementTarget.All} for the total. Each eligible death admitted by the
 * existing kill publisher contributes one unit. Counters are persisted as achievement action
 * statistics and shared across thresholds; returned progress saturates at
 * {@link Integer#MAX_VALUE}. Damage signals alone do not increment these counters.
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
