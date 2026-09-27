package de.htwsaar.stl.questplugin.dialogue.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class DialogueChoice {

    private String text;
    private String next;
    private List<DialogueChoice> choices = new ArrayList<>();

}
