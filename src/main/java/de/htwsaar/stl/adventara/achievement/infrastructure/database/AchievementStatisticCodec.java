package de.htwsaar.stl.adventara.achievement.infrastructure.database;

import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.ActionStatisticTarget;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;

/** Compatibility boundary for the historical string representation of action counters. */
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
                QuestTargetType value = QuestTargetType.valueOf(targetValue);
                target = switch (type) {
                    case BLOCK_BROKEN -> new AchievementTarget.Block(value);
                    case ENTITY_KILLED -> new AchievementTarget.Entity(value);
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
            case AchievementTarget.Block block -> block.value().name();
            case AchievementTarget.Entity entity -> entity.value().name();
        };
    }
}
