package de.htwsaar.stl.questplugin.quests;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.config.AppConfig;
import de.htwsaar.stl.questplugin.events.ChangeQuestStatusEvent;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import de.htwsaar.stl.questplugin.quests.service.ServiceHolder;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.UUID;

public class QuestTestDrive {

    static void main(String[] args) throws Exception {
        System.setProperty("org.jooq.no-logo", "true");

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
//                "de.htwsaar.stl.questplugin");

        ctx.register(AppConfig.class);
        ctx.scan("de.htwsaar.stl.questplugin");
        ctx.refresh();

        Flyway flyway = ctx.getBean(Flyway.class);
        flyway.migrate();

        DSLContext dsl = ctx.getBean(DSLContext.class);

        System.out.println(
                dsl.select()
                        .from("questStatus")
                        .fetch()
        );

        EventBus eventBus = ctx.getBean(EventBus.class);

        ServiceHolder serviceHolder = ctx.getBean(ServiceHolder.class);

        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(UUID.fromString("74f2ee40-dc94-4f89-a108-00b24426673a"), "Quest 2"));


        UUID player =  UUID.randomUUID();

        eventBus.post(new PlayerJoinedEvent(player));

        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Quest 1"));
        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Quest 2"));

        eventBus.post(new ChangeQuestStatusEvent(player, "Quest 1", QuestStatus.COMPLETED));

        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Quest 1"));
        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Quest 2"));
        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(player, "Quest 3"));

        serviceHolder.getQuestStatusService().empty();
    }
}