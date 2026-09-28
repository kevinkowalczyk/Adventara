package de.htwsaar.stl.questplugin.dialogue.domain.config;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class DialogueChoiceConfig {

    private String text;
    private String next;
    private String quest;
    private DialogueAction action;

}
