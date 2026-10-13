package de.htwsaar.stl.adventara.notification.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.notification.application.model.Notification;
import de.htwsaar.stl.adventara.notification.application.model.NotificationDeliveryResult;
import de.htwsaar.stl.adventara.notification.application.model.NotificationPriority;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.chat.AbilityChatNotification;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.chat.QuestChatNotification;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.chat.ReadyQuestsWelcomeNotification;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.title.GuidedTitleNotification;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.title.TitleNotification;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitMessages;
import java.time.Duration;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class NotificationAdaptersMockBukkitTest extends MockBukkitTestBase {

    @Test
    void chatNotificationsSendReadableComponentsToARealMockPlayer() {
        var player = server.addPlayer("Alex");
        new AbilityChatNotification(AbilityType.DOUBLE_DROP_CHANCE, 0.1, 0.2,
                NotificationPriority.NORMAL).send(player);
        assertThat(MockBukkitMessages.plainMessage(player))
                .contains("Double Drop Chance upgraded", "→");

        new QuestChatNotification("First Steps", "Break stone", 5, 10,
                QuestProgressMileStone.HALF, NotificationPriority.LOW).send(player);
        assertThat(MockBukkitMessages.plainMessage(player))
                .contains("First Steps", "Break stone", "50%");

        new ReadyQuestsWelcomeNotification(1).send(player);
        var welcome = player.nextComponentMessage();
        assertThat(plain(welcome)).contains("Welcome back, Alex", "1 quest ready to complete");
        assertThat(welcome.children().getLast().clickEvent())
                .isEqualTo(ClickEvent.runCommand("/quests"));
    }

    @Test
    void titleRenderingKeepsPlainComponentsTimingPriorityAndGuidedChatHint() {
        var player = server.addPlayer("TitleViewer");
        TitleNotification title = new TitleNotification(Component.text("Quest complete"),
                Component.text("First Steps"), null, 0.0f, 0.0f, NotificationPriority.HIGH);
        assertThat(plain(title.title().title())).isEqualTo("Quest complete");
        assertThat(plain(title.title().subtitle())).isEqualTo("First Steps");
        assertThat(title.displayDuration()).isEqualTo(Duration.ofMillis(2400));

        GuidedTitleNotification guided = new GuidedTitleNotification(title, "Open your journal.");
        // PlayerMock does not capture Adventure showTitle(Title); verify rendered title data above
        // and the supported chat hint below.
        guided.send(player);
        assertThat(MockBukkitMessages.plainMessage(player)).contains("Hint:", "Open your journal.");
        assertThat(guided.priority()).isEqualTo(NotificationPriority.HIGH);
        NotificationPresenter presenter = new NotificationPresenter(null);
        var rendered = (TitleNotification) presenter.render(
                new Notification.LevelUp(SkillType.MINING, 2, 3));

        assertThat(plain(rendered.title().title())).contains("Mining Level Up");
        assertThat(plain(rendered.title().subtitle())).isEqualTo("Level 2 → 3");
        assertThat(rendered.priority()).isEqualTo(NotificationPriority.HIGH);
    }

    @Test
    void senderUsesRealPresenterForOnlinePlayerAndReturnsAvailabilityStatus() {
        var player = server.addPlayer("Recipient");
        BukkitNotificationSender sender = new BukkitNotificationSender(
                new NotificationPresenter(null));
        Notification notification = new Notification.ReadyQuestsWelcome(2);

        assertThat(sender.send(player.getUniqueId(), notification))
                .isEqualTo(NotificationDeliveryResult.DELIVERED);
        assertThat(MockBukkitMessages.plainMessage(player))
                .contains("Welcome back, Recipient", "2 quests ready to complete");
        assertThat(sender.send(UUID.randomUUID(), notification))
                .isEqualTo(NotificationDeliveryResult.UNAVAILABLE);
    }

    private static String plain(Component component) {
        return component == null ? ""
                : PlainTextComponentSerializer.plainText().serialize(component);
    }
}
