package de.htwsaar.stl.questplugin.quests;

import de.htwsaar.stl.questplugin.quests.loader.QuestLoader;
import de.htwsaar.stl.questplugin.quests.model.QuestList;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;

public class QuestTestDrive {

    static void main(String[] args) throws Exception {
        URL resourceURL = QuestTestDrive.class.getClassLoader().getResource("quests");
        Path questDir = Paths.get(resourceURL.toURI());

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                "de.htwsaar.stl.questplugin.quests");

        QuestLoader loader = ctx.getBean(QuestLoader.class);

        QuestList quests = loader.loadAll(questDir);

        System.out.println(quests.getQuests().values());
    }
}