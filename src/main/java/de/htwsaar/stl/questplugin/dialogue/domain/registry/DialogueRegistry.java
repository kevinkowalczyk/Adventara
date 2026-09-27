package de.htwsaar.stl.questplugin.dialogue.domain.registry;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;
import de.htwsaar.stl.questplugin.dialogue.domain.exception.DialogueException;
import de.htwsaar.stl.questplugin.dialogue.domain.loader.DialogueLoader;
import de.htwsaar.stl.questplugin.dialogue.domain.mapper.DialogueMapper;
import de.htwsaar.stl.questplugin.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.DialogueValidationResult;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.DialogueValidator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class DialogueRegistry {

    private final DialogueLoader loader;
    private final DialogueValidator validator;
    private final DialogueMapper mapper;
    private final List<String> dialogueNames;

    public DialogueRegistry(
            DialogueLoader loader,
            DialogueValidator validator, DialogueMapper mapper,
            @Qualifier("dialogueResourceNames") List<String> dialogueNames
    ) {
        this.loader = loader;
        this.validator = validator;
        this.mapper = mapper;
        this.dialogueNames = dialogueNames;
    }

    public List<Dialogue> loadValidatedDialogues() {

        try {
            List<DialogueConfig> configs = loader.loadAll(dialogueNames);
            List<DialogueValidationResult> errors = validator.validateAll(configs);

            if (!errors.isEmpty()) {
                String details = errors.stream()
                        .map(DialogueValidationResult::toString)
                        .collect(Collectors.joining(System.lineSeparator()));

                throw new DialogueException("Dialogue validation failed:" + System.lineSeparator() + details);
            }
            return configs.stream().map(mapper).toList();
        } catch (IOException e) {
            throw new DialogueException("Could not load dialogue definitions", e);
        }
    }
}
