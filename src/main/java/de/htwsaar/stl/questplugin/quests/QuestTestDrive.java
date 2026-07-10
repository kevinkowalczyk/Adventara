package de.htwsaar.stl.questplugin.quests;

import de.htwsaar.stl.questplugin.database.quest.list.QuestsDao;
import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusDao;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.UUID;

public class QuestTestDrive {

    static void main(String[] args) throws Exception {
        System.setProperty("org.jooq.no-logo", "true");

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                "de.htwsaar.stl.questplugin");


        Flyway flyway = ctx.getBean(Flyway.class);
        flyway.migrate();

        DSLContext dsl = ctx.getBean(DSLContext.class);

        System.out.println(
                dsl.select()
                        .from("questStatus")
                        .fetch()
        );

        QuestsDao dao = ctx.getBean(QuestsDao.class);
        QuestStatusDao statusDao = ctx.getBean(QuestStatusDao.class);

        System.out.println(statusDao.getQuestStatus(UUID.fromString("74f2ee40-dc94-4f89-a108-00b24426673a"), "Quest 2"));

//        System.out.println(dao.getQuests());
    }
}