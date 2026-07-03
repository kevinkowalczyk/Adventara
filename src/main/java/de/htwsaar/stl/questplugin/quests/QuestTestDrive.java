package de.htwsaar.stl.questplugin.quests;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.registry.QuestRegistry;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class QuestTestDrive {

    static void main(String[] args) throws Exception {
        URL resourceURL = QuestTestDrive.class.getClassLoader().getResource("quests");
        Path questDir = Paths.get(resourceURL.toURI());

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                "de.htwsaar.stl.questplugin");

        QuestRegistry reg2 = ctx.getBean(QuestRegistry.class);

        Flyway flyway = ctx.getBean(Flyway.class);
        flyway.migrate();

        DSLContext dsl = ctx.getBean(DSLContext.class);

        System.out.println(
                dsl.select()
                        .from("questStatus")
                        .fetch()
        );

        List<Quest> quests = reg2.loadValidatedQuests(questDir);

        System.out.println(quests);
    }
}