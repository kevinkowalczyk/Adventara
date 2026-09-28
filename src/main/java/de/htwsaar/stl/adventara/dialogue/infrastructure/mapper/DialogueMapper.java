package de.htwsaar.stl.adventara.dialogue.infrastructure.mapper;

import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueChoiceConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueNodeConfig;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

@Component
public class DialogueMapper implements Function<DialogueConfig, Dialogue> {

    @Override
    public Dialogue apply(DialogueConfig config) {
        Map<String, DialogueNode> nodes = new LinkedHashMap<>();

        config.getNodes()
                .forEach((key, node) -> nodes.put(key, mapNode(node)));

        return new Dialogue(config.getId(), config.getStart(), nodes);
    }

    private DialogueNode mapNode(DialogueNodeConfig config) {
        return new DialogueNode(config.getText(),
                config.getChoices().stream().map(this::mapChoice).toList());
    }

    private DialogueChoice mapChoice(DialogueChoiceConfig config) {
        return new DialogueChoice(config.getText(), config.getNext(), config.getQuest(), config.getAction());
    }
}
