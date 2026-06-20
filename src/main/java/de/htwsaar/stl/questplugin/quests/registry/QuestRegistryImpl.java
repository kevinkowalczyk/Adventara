package de.htwsaar.stl.questplugin.quests.registry;

import de.htwsaar.stl.questplugin.quests.exception.QuestValidateException;
import de.htwsaar.stl.questplugin.quests.loader.QuestLoader;
import de.htwsaar.stl.questplugin.quests.model.Quest;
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

    public List<Quest> loadValidatedQuests(Path dir) throws IOException {
        List<Quest> quests = loader.loadAll(dir);
        boolean f = validator.validateAll(quests);

        if (!f) {
            throw new QuestValidateException("Validation failed");
        }

        return quests;

    }
}