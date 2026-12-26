package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.FileDefinitionConfig;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter @Setter
public class DialogueConfig extends FileDefinitionConfig {

    private String id;
    private String start;
    private int priority;
    private DialogueConditionConfig condition;

    private Map<String, DialogueNodeConfig> nodes = new LinkedHashMap<>();

}
