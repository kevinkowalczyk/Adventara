package io.github.kevinkowalczyk.adventara.achievement.domain.model.progress;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import java.util.Objects;

/** Immutable input buffered while a player's coordinated load is unfinished. */
public sealed interface AchievementChange {
    AchievementProgressKey progressKey();

    record Action(AchievementStatisticKey statistic) implements AchievementChange {
        public Action {
            Objects.requireNonNull(statistic);
        }
        @Override
        public AchievementProgressKey progressKey() {
            return statistic.progressKey();
        }
    }

    /** One block action carries all tag memberships so its aggregate counter advances once. */
    record BlockAction(BlockSource source) implements AchievementChange {
        public BlockAction {
            Objects.requireNonNull(source, "source");
        }

        @Override
        public AchievementProgressKey progressKey() {
            return new AchievementProgressKey(AchievementRequirementType.BLOCK_BROKEN,
                    new AchievementTarget.Block(source.key()));
        }
    }

    record Source(AchievementProgressKey progressKey) implements AchievementChange {
        public Source {
            Objects.requireNonNull(progressKey);
        }
    }

    record Observation(AchievementProgressKey progressKey, String identity, int value)
            implements AchievementChange {

        public Observation {
            Objects.requireNonNull(progressKey);
            Objects.requireNonNull(identity);
            if (progressKey.type() == AchievementRequirementType.BLOCK_BROKEN
                    || progressKey.type() == AchievementRequirementType.ENTITY_KILLED) {
                throw new IllegalArgumentException("Action counters require recordAction");
            }
            if (identity.isBlank() || value < 0) {
                throw new IllegalArgumentException(
                        "Source identity must be nonblank and value >= 0");
            }
        }
    }
}
