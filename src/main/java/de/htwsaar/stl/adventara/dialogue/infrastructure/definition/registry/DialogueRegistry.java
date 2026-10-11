package de.htwsaar.stl.adventara.dialogue.infrastructure.definition.registry;

import de.htwsaar.stl.adventara.dialogue.domain.exception.DialogueException;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.loader.DialogueLoader;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.DialogueValidationResult;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.DialogueValidator;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterCatalogQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class DialogueRegistry {

    private final DialogueLoader loader;
    private final DialogueValidator validator;
    private final DialogueMapper mapper;
    private final List<String> dialogueNames;
    private final QuestCatalogQuery questCatalog;
    private final EncounterCatalogQuery encounterCatalog;

    public DialogueRegistry(
            DialogueLoader loader,
            DialogueValidator validator, DialogueMapper mapper,
            @Qualifier("dialogueResourceNames") List<String> dialogueNames, QuestCatalogQuery questCatalog,
            EncounterCatalogQuery encounterCatalog
    ) {
        this.loader = loader;
        this.validator = validator;
        this.mapper = mapper;
        this.dialogueNames = dialogueNames;
        this.questCatalog = questCatalog;
        this.encounterCatalog = encounterCatalog;
    }

    public List<Dialogue> loadValidatedDialogues() {

        try {
            List<DialogueConfig> configs = loader.loadAll(dialogueNames);
            Set<String> quests = questCatalog.allQuests().keySet();
            List<DialogueValidationResult> errors = validator.validateAll(
                    configs, quests, encounterCatalog.encounterIds());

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
