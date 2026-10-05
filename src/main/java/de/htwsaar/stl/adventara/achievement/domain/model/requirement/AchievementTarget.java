package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.EnumSet;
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

    record Block(QuestTargetType value) implements ActionStatisticTarget {
        public Block {
            Objects.requireNonNull(value);
            if (!EnumSet.range(QuestTargetType.WOOD, QuestTargetType.NETHER_WART).contains(value)) {
                throw new IllegalArgumentException("Not a block target: " + value);
            }
        }
    }

    record Entity(QuestTargetType value) implements ActionStatisticTarget {
        public Entity {
            Objects.requireNonNull(value);
            if (!EnumSet.range(QuestTargetType.GOBLIN, QuestTargetType.MUSHROOM_COW)
                    .contains(value)) {
                throw new IllegalArgumentException("Not an entity target: " + value);
            }
        }
    }
}
