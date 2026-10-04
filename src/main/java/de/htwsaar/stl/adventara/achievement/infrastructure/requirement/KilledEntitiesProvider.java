package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.UUID;

/** Eligible deaths attributed to a player by the existing kill publisher. Persisted cumulative units per QuestTargetType or total (*). */
@Component
@RequiredArgsConstructor
public class KilledEntitiesProvider implements AchievementRequirementProvider {
    private final AchievementCache cache;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.ENTITY_KILLED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return cache.withPlayer(player, state -> (int) Math.min(Integer.MAX_VALUE,
                state.statistics().getOrDefault(new AchievementStatisticKey(getSupportedType(), requirement.getTarget()), 0L)));
    }
}
