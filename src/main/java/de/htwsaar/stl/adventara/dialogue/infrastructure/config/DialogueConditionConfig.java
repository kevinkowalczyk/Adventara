package de.htwsaar.stl.adventara.dialogue.infrastructure.config;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class DialogueConditionConfig {

    private List<QuestStatusDefinitionConfig> quests;
    private List<SkillStatusDefinitionConfig> skills;

}