package io.github.kevinkowalczyk.adventara.achievement.infrastructure.database;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.ActionStatisticTarget;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;

/** Persistence boundary for canonical source keys, prefixed block tags and aggregate counters. */
public final class AchievementStatisticCodec {
    private AchievementStatisticCodec() {
    }

    public static AchievementStatisticKey decode(String typeValue, String targetValue) {
        try {
            ActionStatisticType type = ActionStatisticType.valueOf(typeValue);
            ActionStatisticTarget target;
            if (targetValue.equals("*")) {
                target = AchievementTarget.All.INSTANCE;
            } else {
                target = switch (type) {
                    case BLOCK_BROKEN -> targetValue.startsWith("#")
                            ? new AchievementTarget.BlockTag(new BlockTagKey(targetValue.substring(1)))
                            : new AchievementTarget.Block(new BlockKey(targetValue));
                    case ENTITY_KILLED -> new AchievementTarget.Entity(new EnemyKey(targetValue));
                };
            }
            return new AchievementStatisticKey(type, target);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid persisted achievement statistic "
                    + typeValue + "/" + targetValue, exception);
        }
    }

    public static String encodeTarget(ActionStatisticTarget target) {
        return switch (target) {
            case AchievementTarget.All ignored -> "*";
            case AchievementTarget.Block block -> block.value().namespacedKey();
            case AchievementTarget.BlockTag tag -> "#" + tag.value().namespacedKey();
            case AchievementTarget.Entity entity -> entity.value().namespacedKey();
        };
    }
}
