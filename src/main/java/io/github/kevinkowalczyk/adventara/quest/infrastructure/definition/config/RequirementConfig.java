package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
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
