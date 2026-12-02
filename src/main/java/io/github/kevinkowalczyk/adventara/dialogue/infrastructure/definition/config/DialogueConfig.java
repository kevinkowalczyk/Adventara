package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter @Setter
public class DialogueConfig {

    private String id;
    private String start;
    private int priority;
    private DialogueConditionConfig condition;

    private Map<String, DialogueNodeConfig> nodes = new LinkedHashMap<>();

}
