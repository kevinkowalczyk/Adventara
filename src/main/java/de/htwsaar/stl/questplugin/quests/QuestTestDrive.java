package de.htwsaar.stl.questplugin.quests;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.ChangeQuestStatusEvent;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.service.ServiceHolder;
import de.htwsaar.stl.questplugin.service.status.QuestStatus;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.UUID;

public class QuestTestDrive {

    static void main(String[] args) throws Exception {
        System.setProperty("org.jooq.no-logo", "true");

        // don't scan for minecraft listeners
        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                "de.htwsaar.stl.questplugin.config",
                "de.htwsaar.stl.questplugin.quests",
                "de.htwsaar.stl.questplugin.service",
                "de.htwsaar.stl.events",
                "de.htwsaar.stl.questplugin.database");

        Flyway flyway = ctx.getBean(Flyway.class);
        flyway.migrate();

        DSLContext dsl = ctx.getBean(DSLContext.class);

        System.out.println(
                dsl.select()
                        .from("questStatus")
                        .fetch()
        );

//        EventBus eventBus = ctx.getBean(EventBus.class);
//
//        ServiceHolder serviceHolder = ctx.getBean(ServiceHolder.class);
//
//        UUID player = UUID.randomUUID();
//
//        eventBus.post(new PlayerJoinedEvent(player));
//
//        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Goblin Slayer 1"));
//        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Goblin Slayer 2"));
//
//        eventBus.post(new ChangeQuestStatusEvent(player, "Quest 1", QuestStatus.COMPLETED));
//
//        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Goblin Slayer 1"));
//        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Goblin Slayer 2"));
//        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Goblin Slayer 3"));
//
//        serviceHolder.getQuestStatusService().empty();
    }
}