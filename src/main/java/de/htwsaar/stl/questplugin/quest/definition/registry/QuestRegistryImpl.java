package de.htwsaar.stl.questplugin.quest.definition.registry;

import de.htwsaar.stl.questplugin.quest.definition.exception.QuestValidateException;
import de.htwsaar.stl.questplugin.quest.definition.loader.QuestLoader;
import de.htwsaar.stl.questplugin.quest.definition.validator.CyclicDependencyValidator;
import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidator;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;

@RequiredArgsConstructor
@Component
public class QuestRegistryImpl implements QuestRegistry {

    private final QuestLoader loader;
    private final QuestValidator validator;
    private final List<String> resourceNames;
    private final Logger logger;
    private final CyclicDependencyValidator cyclicDependencyValidator;

    @Override
    public List<Quest> loadValidatedQuests() {

        try {
            List<Quest> quests = loader.loadAll(resourceNames);
            List<QuestValidationError> errors = validator.validateAll(quests);
            if (!errors.isEmpty()) {
                logger.severe("Quest validation errors: (" + errors.size() + " errors found).");
                errors.forEach(e -> logger.severe(" - " + e.toString()));
                throw new QuestValidateException("Validation failed! See error messages for more details.");
            }
            boolean cycleFree = cyclicDependencyValidator.validateNoCyclicDependencies(quests);
            if (!cycleFree) {
                logger.severe("Quest validation errors: Cyclic dependencies found.");
                throw new QuestValidateException("Validation failed! Quests contain cyclic dependencies.");
            }
            return quests;
        } catch (IOException e) {
            logger.severe("Failed to load quests.");
            throw new QuestValidateException("Validation failed. Likely something to do with loading the Quest.", e);
        }
    }
}