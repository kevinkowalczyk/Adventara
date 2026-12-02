package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class DialogueConditionConfig {

    private List<QuestStatusDefinitionConfig> quests;
    private List<SkillStatusDefinitionConfig> skills;
    private List<EncounterStatusDefinitionConfig> encounters;

}
