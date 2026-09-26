package de.htwsaar.stl.questplugin.dialogue.domain.config;

import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter @Setter
public class DialogueConfig {

    private String id;
    private String start;

    private Map<String, DialogueNodeConfig> nodes = new LinkedHashMap<>();

}
