package de.htwsaar.stl.questplugin.dialogue.domain.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record Dialogue(String id, String start, Map<String, DialogueNode> nodes) {

    public Dialogue {
        nodes = Collections.unmodifiableMap(new LinkedHashMap<>(nodes));
    }
}
