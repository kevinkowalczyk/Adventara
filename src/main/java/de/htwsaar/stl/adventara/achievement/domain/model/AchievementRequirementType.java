package de.htwsaar.stl.adventara.achievement.domain.model;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.EnumSet;

public enum AchievementRequirementType {
    FIGHTING_QUEST_COMPLETED,
    WOOD_QUEST_COMPLETED,
    QUEST_COMPLETED,
    QUEST_CATEGORY_COMPLETED,
    CAMPAIGN_COMPLETED,
    SKILL_LEVEL,
    STRUCTURE_DISCOVERED,
    BLOCK_BROKEN,
    ENTITY_KILLED;

    public boolean isActionStatistic() {
        return this == BLOCK_BROKEN || this == ENTITY_KILLED;
    }

    /** Validates target syntax before definitions enter the registry. */
    public void validateTarget(String target, int amount) {
        switch (this) {
            case FIGHTING_QUEST_COMPLETED, WOOD_QUEST_COMPLETED -> {
                if (!target.equals("*")) {
                    throw new IllegalArgumentException("requires target *");
                }
            }
            case QUEST_COMPLETED, CAMPAIGN_COMPLETED -> {
                if (!target.equals("*") && (!target.matches("[A-Za-z0-9_.:-]+") || amount != 1)) {
                    throw new IllegalArgumentException(
                            "a specific ID requires a valid identifier and amount 1");
                }
            }
            case QUEST_CATEGORY_COMPLETED -> QuestType.valueOf(target);
            case SKILL_LEVEL -> SkillType.valueOf(target);
            case BLOCK_BROKEN, ENTITY_KILLED -> {
                if (!target.equals("*")) {
                    var value = QuestTargetType.valueOf(target);
                    var first =
                            this == BLOCK_BROKEN ? QuestTargetType.WOOD : QuestTargetType.GOBLIN;
                    var last = this == BLOCK_BROKEN ? QuestTargetType.NETHER_WART
                                                    : QuestTargetType.MUSHROOM_COW;
                    if (!EnumSet.range(first, last).contains(value)) {
                        throw new IllegalArgumentException(
                                "invalid target for " + this + ": " + target);
                    }
                }
            }
            case STRUCTURE_DISCOVERED -> {
                if (!target.equals("*")) {
                    StructureType.valueOf(target);
                }
            }
        }
    }
}
