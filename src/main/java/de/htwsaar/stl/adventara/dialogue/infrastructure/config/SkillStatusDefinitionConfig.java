package de.htwsaar.stl.adventara.dialogue.infrastructure.config;

import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class SkillStatusDefinitionConfig {

    private SkillType type;
    private int level;

}
