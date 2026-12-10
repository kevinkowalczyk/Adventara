package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Objects;

/** A source-specific measurement target. Raw configuration values never enter this model. */
public sealed interface AchievementTarget
        permits ActionStatisticTarget, AchievementTarget.QuestId, AchievementTarget.CampaignId,
                AchievementTarget.QuestCategory, AchievementTarget.Skill,
                AchievementTarget.Structure {
    /** Explicit aggregate target, independent of the configuration's wildcard spelling. */
    enum All implements ActionStatisticTarget {
        INSTANCE
    }

    record QuestId(String value) implements AchievementTarget {
        public QuestId {
            Objects.requireNonNull(value);
            if (value.isBlank()) {
                throw new IllegalArgumentException("Quest ID must not be blank");
            }
        }
    }

    record CampaignId(String value) implements AchievementTarget {
        public CampaignId {
            Objects.requireNonNull(value);
            if (value.isBlank()) {
                throw new IllegalArgumentException("Campaign ID must not be blank");
            }
        }
    }

    record QuestCategory(QuestType value) implements AchievementTarget {
        public QuestCategory {
            Objects.requireNonNull(value);
        }
    }

    record Skill(SkillType value) implements AchievementTarget {
        public Skill {
            Objects.requireNonNull(value);
        }
    }

    record Structure(StructureType value) implements AchievementTarget {
        public Structure {
            Objects.requireNonNull(value);
        }
    }

    record Block(BlockKey value) implements ActionStatisticTarget {
        public Block {
            Objects.requireNonNull(value);
        }
    }

    record BlockTag(BlockTagKey value) implements ActionStatisticTarget {
        public BlockTag {
            Objects.requireNonNull(value);
        }
    }

    record Entity(EnemyKey value) implements ActionStatisticTarget {
        public Entity {
            Objects.requireNonNull(value);
        }
    }
}
