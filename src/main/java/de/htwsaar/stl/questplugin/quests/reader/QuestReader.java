package de.htwsaar.stl.questplugin.quests.reader;

import org.yaml.snakeyaml.Yaml;
import de.htwsaar.stl.questplugin.quests.management.*;

import java.io.File;
import java.io.InputStream;

public class QuestReader {

    public QuestList readQuests(String folder) {
        QuestList list = new QuestList();
        File url = new File(folder);

        for (File file : url.listFiles()) {
            Quest quest = interpret(file);
            list.addQuest(quest);
        }

        return list;
    }

    private Quest interpret(File file) {
        InputStream inputStream = QuestReader.class.getClassLoader().getResourceAsStream("quests" + "/" +file.getName());
        Yaml yaml = new Yaml();
        return yaml.loadAs(inputStream, Quest.class);
    }

    static void main(String[] args) {
        QuestList questList1;
        QuestReader questReader = new QuestReader();
        questList1 = questReader.readQuests("QuestPlugin/src/main/resources/Quests");
        QuestValidator questValidator = new QuestValidator(questList1);
        boolean allValid = questValidator.validateAll();
        System.out.println(allValid);
        questList1.getQuests().values().forEach(System.out::println);
    }
}
