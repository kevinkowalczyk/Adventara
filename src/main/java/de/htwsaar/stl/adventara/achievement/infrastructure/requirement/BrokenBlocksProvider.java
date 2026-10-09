package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Reads cumulative eligible block-break counts from {@link AchievementCache}.
 *
 * <p>The target is {@code AchievementTarget.Block} for one exact block key,
 * {@code AchievementTarget.BlockTag} for a shared tag, or {@code AchievementTarget.All} for the total. Each action admitted by the existing
 * natural-block gameplay publisher contributes one unit. Counters are persisted as achievement
 * action statistics and shared across thresholds; returned progress saturates at
 * {@link Integer#MAX_VALUE}. This provider reads counters rather than classifying Bukkit events.
 */
@Component
@RequiredArgsConstructor
public class BrokenBlocksProvider implements AchievementRequirementProvider {
    private final AchievementCache cache;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.BLOCK_BROKEN;
    }

    @Override
    public int getProgress(UUID playerId, AchievementProgressKey key) {
        AchievementStatisticKey statistic = switch (key.target()) {
            case AchievementTarget.All all ->
                    new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN, all);
            case AchievementTarget.Block target ->
                    new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN, target);
            case AchievementTarget.BlockTag target ->
                    new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN, target);
            default -> throw new IllegalArgumentException("Not an action measurement: " + key);
        };
        return cache.withPlayer(playerId,
                state -> (int) Math.min(Integer.MAX_VALUE,
                        state.statistics().getOrDefault(
                                statistic,
                                0L)));
    }
}
