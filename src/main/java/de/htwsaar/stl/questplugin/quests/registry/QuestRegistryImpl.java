package de.htwsaar.stl.questplugin.quests.registry;

import de.htwsaar.stl.questplugin.quests.exception.QuestValidateException;
import de.htwsaar.stl.questplugin.quests.loader.QuestLoader;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@RequiredArgsConstructor
@Component
public class QuestRegistryImpl implements QuestRegistry {

    private final QuestLoader loader;
    private final QuestValidator validator;
    private final List<String> resourceNames;

    public List<Quest> loadValidatedQuests() throws IOException {
        List<Quest> quests = loader.loadAll(resourceNames);
        List<QuestValidationError> errors = validator.validateAll(quests);

        if (!errors.isEmpty()) {
            for (QuestValidationError error : errors) {
                System.err.println(error);
            }
            throw new QuestValidateException("Validation failed! See error messages for more details.");
        }

        return quests;
    }
}