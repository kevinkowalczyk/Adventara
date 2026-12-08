package io.github.kevinkowalczyk.adventara.dialogue.domain.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.Condition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import java.util.List;

public record Dialogue(
        DialogueId id,
        String start,
        Map<String, DialogueNode> nodes,
        List<Condition> conditions,
        int priority
) {

    public Dialogue(DialogueId id, String start, Map<String, DialogueNode> nodes) {
        this(id, start, nodes, List.of(), 0);
    }

    public Dialogue {
        nodes = Collections.unmodifiableMap(new LinkedHashMap<>(nodes));
        conditions = List.copyOf(conditions);
    }

    public boolean isAvailable(ConditionContext context) {
        return conditions.stream().allMatch(condition -> condition.isMet(context));
    }
}
