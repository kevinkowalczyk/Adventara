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
 * Verified eligible block breaks from the existing natural-block publisher. Persisted cumulative
 * units per QuestTargetType or total (*).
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
    public int getProgress(UUID playerId, AchievementRequirement requirement) {
        return cache.withPlayer(playerId,
                state -> (int) Math.min(Integer.MAX_VALUE,
                        state.statistics().getOrDefault(
                                new AchievementStatisticKey(
                                        ActionStatisticType.BLOCK_BROKEN,
                                        (ActionStatisticTarget) requirement.getTarget()),
                                0L)));
    }
}
