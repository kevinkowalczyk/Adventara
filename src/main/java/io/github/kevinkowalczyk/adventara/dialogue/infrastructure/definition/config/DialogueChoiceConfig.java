package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class DialogueChoiceConfig {

    private String text;
    private String next;
    private String quest;
    private String encounter;
    private String action;
    private DialogueConditionConfig condition;

}
