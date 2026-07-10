package de.htwsaar.stl.questplugin.quests;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.registry.QuestRegistry;
import de.htwsaar.stl.questplugin.quests.service.QuestService;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import de.htwsaar.stl.questplugin.quests.service.QuestStatusService;
import de.htwsaar.stl.questplugin.quests.service.ServiceHolder;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import java.util.List;
import java.util.UUID;

public class QuestTestDrive {

    static QuestStatusService questStatusService;

    static void main(String[] args) throws Exception {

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

        /*QuestService questService = ctx.getBean(QuestService.class);
        questStatusService = ctx.getBean(QuestStatusService.class);

        List<Quest> quests = questService.getAllQuests().values().stream().toList();
        QuestStatus status = questStatusService.getQuestStatus(UUID.randomUUID(), "Quest 1");

        System.out.println(quests);
        System.out.println(status);
        questStatusService.empty();



        EventBus eventBus = ctx.getBean(EventBus.class);

        eventBus.post(new PlayerJoinedEvent(UUID.randomUUID()));

        System.out.println("asdf");*/

        ServiceHolder serviceHolder = ctx.getBean(ServiceHolder.class);

        EventBus eventBus = ctx.getBean(EventBus.class);

        List<Quest> quests = serviceHolder.getQuestService().getAllQuests().values().stream().toList();
        System.out.println(quests);


        UUID uuid = UUID.randomUUID();

        eventBus.post(new PlayerJoinedEvent(uuid));
        System.out.println(serviceHolder.getQuestStatusService().getQuestStatus(uuid, "Quest 2"));

        System.out.println("asdf");



    }
}