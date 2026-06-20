package de.htwsaar.stl.questplugin.quests;

import de.htwsaar.stl.questplugin.quests.loader.YamlQuestLoaderImpl;
import de.htwsaar.stl.questplugin.quests.model.QuestList;
import de.htwsaar.stl.questplugin.quests.parser.YamlQuestParserImpl;

import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;

public class QuestTestDrive {

    static void main(String[] args) throws Exception {

        URL resourceURL = QuestTestDrive.class.getClassLoader().getResource("quests");

        Path questDir = Paths.get(resourceURL.toURI());

        YamlQuestParserImpl parser = new YamlQuestParserImpl();
        YamlQuestLoaderImpl loader = new YamlQuestLoaderImpl(parser);

        QuestList quests = loader.loadAll(questDir);

        System.out.println(quests.getQuests().values());
    }
}