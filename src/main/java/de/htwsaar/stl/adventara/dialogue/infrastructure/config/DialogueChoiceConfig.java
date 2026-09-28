package de.htwsaar.stl.adventara.dialogue.infrastructure.config;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class DialogueChoiceConfig {

    private String text;
    private String next;
    private String quest;
    private DialogueAction action;
    private DialogueConditionConfig condition;

}
