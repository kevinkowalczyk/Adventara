package de.htwsaar.stl.questplugin.quests.loader;

import de.htwsaar.stl.questplugin.quests.exception.QuestValidateException;
import de.htwsaar.stl.questplugin.quests.model.QuestList;
import de.htwsaar.stl.questplugin.quests.parser.QuestParser;
import de.htwsaar.stl.questplugin.quests.parser.YamlQuestParserImpl;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidator;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidatorImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

@RequiredArgsConstructor
@Primary
@Component
public class YamlQuestLoaderImpl implements QuestLoader {

    private final QuestParser parser;

    @Override
    public QuestList loadAll(Path directory) throws IOException {
        QuestList quests = new QuestList();

        try (Stream<Path> files = Files.list(directory)){
            for (Path file : files.toList()) {
                if (!file.toString().endsWith(".yml")) {
                    continue;
                } try (InputStream is = Files.newInputStream(file)) {
                    quests.addQuest(parser.parse(is));
                }
            }
        }

        QuestValidator questValidator = new QuestValidatorImpl(quests);

        if (!questValidator.validateAll()) {
            throw new QuestValidateException("Validation failed!");
        }

        return quests;
    }
}
