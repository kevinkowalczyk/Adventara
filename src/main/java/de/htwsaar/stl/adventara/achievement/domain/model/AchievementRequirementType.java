package de.htwsaar.stl.adventara.achievement.domain.model;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;

public enum AchievementRequirementType {
    FIGHTING_QUEST_COMPLETED,
    WOOD_QUEST_COMPLETED,
    QUEST_COMPLETED,
    QUEST_CATEGORY_COMPLETED,
    CAMPAIGN_COMPLETED,
    SKILL_LEVEL,
    STRUCTURE_DISCOVERED;

    /** Validates target syntax before definitions enter the registry. */
    public void validateTarget(String target, int amount) {
        switch (this) {
            case FIGHTING_QUEST_COMPLETED, WOOD_QUEST_COMPLETED -> {
                if (!target.equals("*")) throw new IllegalArgumentException("requires target *");
            }
            case QUEST_COMPLETED, CAMPAIGN_COMPLETED -> {
                if (!target.equals("*") && (!target.matches("[A-Za-z0-9_.:-]+") || amount != 1))
                    throw new IllegalArgumentException("a specific ID requires a valid identifier and amount 1");
            }
            case QUEST_CATEGORY_COMPLETED -> QuestType.valueOf(target);
            case SKILL_LEVEL -> SkillType.valueOf(target);
            case STRUCTURE_DISCOVERED -> { if (!target.equals("*")) StructureType.valueOf(target); }
        }
    }
}
