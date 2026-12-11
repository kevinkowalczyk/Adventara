package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.exception.DialogueException;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.loader.DialogueLoader;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidationResult;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterCatalogQuery;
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
    private final List<String> resourceNames;
    private final QuestCatalogQuery questCatalog;
    private final EncounterCatalogQuery encounterCatalog;

    public DialogueRegistry(
            DialogueLoader loader,
            DialogueValidator validator, DialogueMapper mapper,
            @Qualifier("dialogueResourceNames") List<String> resourceNames, QuestCatalogQuery questCatalog,
            EncounterCatalogQuery encounterCatalog
    ) {
        this.loader = loader;
        this.validator = validator;
        this.mapper = mapper;
        this.resourceNames = resourceNames;
        this.questCatalog = questCatalog;
        this.encounterCatalog = encounterCatalog;
    }

    public List<Dialogue> loadValidatedDialogues() {

        try {
            List<DialogueConfig> configs = loader.loadAll(resourceNames);
            Set<String> quests = questCatalog.allQuests().keySet().stream()
                    .map(QuestId::value)
                    .collect(Collectors.toUnmodifiableSet());
            List<DialogueValidationResult> errors = validator.validateAll(
                    configs, quests, encounterCatalog.encounterIds().stream()
                            .map(EncounterId::value)
                            .collect(Collectors.toUnmodifiableSet()));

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
