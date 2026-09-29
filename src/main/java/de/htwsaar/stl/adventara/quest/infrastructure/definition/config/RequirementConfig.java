package de.htwsaar.stl.adventara.quest.infrastructure.definition.config;

import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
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
