package de.htwsaar.stl.questplugin.dialogue.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter @Setter
public class Dialogue {

    private String id;
    private String start;

    private Map<String, DialogueChoice> nodes = new LinkedHashMap<>();


}
