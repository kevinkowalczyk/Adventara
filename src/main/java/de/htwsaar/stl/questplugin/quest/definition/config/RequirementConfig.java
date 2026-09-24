package de.htwsaar.stl.questplugin.quest.definition.config;

import de.htwsaar.stl.questplugin.quest.model.requirement.RequirementType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.Getter;
import lombok.Setter;

/** Raw requirement fields read from YAML, before structural validation. */
@Getter @Setter
public class RequirementConfig {
    private RequirementType type;
    private SkillType skill;
    private String quest;
    private int level;
    private String npc;
}
