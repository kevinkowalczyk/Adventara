package de.htwsaar.stl.questplugin.quest.model;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class Requirement {

    private RequirementType type;

    private SkillType skill;
    private String quest;
    private int level;

    public String getDisplayName() {
        if (quest != null) {
            return "Quest: " + quest;
        }

        if (skill != null) {
            return skill.name() + " Level " + level;
        }

        return "Unknown";
    }
}