package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.UUID;

/** Verified eligible block breaks from the existing natural-block publisher. Persisted cumulative units per QuestTargetType or total (*). */
@Component
@RequiredArgsConstructor
public class BrokenBlocksProvider implements AchievementRequirementProvider {
    private final AchievementCache cache;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.BLOCK_BROKEN; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return cache.withPlayer(player, state -> (int) Math.min(Integer.MAX_VALUE,
                state.statistics().getOrDefault(new AchievementStatisticKey(getSupportedType(), requirement.getTarget()), 0L)));
    }
}
