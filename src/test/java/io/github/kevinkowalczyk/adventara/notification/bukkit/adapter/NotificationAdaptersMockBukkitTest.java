package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationDeliveryResult;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.AbilityChatNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.QuestChatNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.ReadyQuestsWelcomeNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title.GuidedTitleNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title.TitleNotification;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitMessages;
import java.time.Duration;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NotificationAdaptersMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class Chat {

        @Test
        void sendReadableComponentsToARealMockPlayer() {
            // Arrange
            var player = server.addPlayer("Alex");

            // Act
            new AbilityChatNotification(AbilityType.DOUBLE_DROP_CHANCE, 0.1, 0.2,
                    NotificationPriority.NORMAL).send(player);

            // Assert
            assertThat(MockBukkitMessages.plainMessage(player))
                    .contains("Double Drop Chance upgraded", "→");

            // Act
            new QuestChatNotification("First Steps", "Break stone", 5, 10,
                    QuestProgressMileStone.HALF, NotificationPriority.LOW).send(player);

            // Assert
            assertThat(MockBukkitMessages.plainMessage(player))
                    .contains("First Steps", "Break stone", "50%");

            // Act
            new ReadyQuestsWelcomeNotification(1).send(player);
            var welcome = player.nextComponentMessage();

            // Assert
            assertThat(plain(welcome)).contains("Welcome back, Alex", "1 quest ready to complete");
            assertThat(welcome.children().getLast().clickEvent())
                    .isEqualTo(ClickEvent.runCommand("/quests"));
        }
    }

    @Nested
    class Title {

        @Test
        void keepsPlainComponentsTimingPriorityAndGuidedChatHint() {
            // Arrange
            var player = server.addPlayer("TitleViewer");
            TitleNotification title = new TitleNotification(Component.text("Quest complete"),
                    Component.text("First Steps"), null, 0.0f, 0.0f, NotificationPriority.HIGH);
            GuidedTitleNotification guided = new GuidedTitleNotification(title, "Open your journal.");
            NotificationPresenter presenter = new NotificationPresenter(null);

            // Assert
            assertThat(plain(title.title().title())).isEqualTo("Quest complete");
            assertThat(plain(title.title().subtitle())).isEqualTo("First Steps");
            assertThat(title.displayDuration()).isEqualTo(Duration.ofMillis(2400));

            // Act
            // PlayerMock does not capture Adventure showTitle(Title); verify rendered title data above
            // and the supported chat hint below.
            guided.send(player);

            // Assert
            assertThat(MockBukkitMessages.plainMessage(player)).contains("Hint:", "Open your journal.");
            assertThat(guided.priority()).isEqualTo(NotificationPriority.HIGH);

            // Act
            var rendered = (TitleNotification) presenter.render(
                    new Notification.LevelUp(SkillType.MINING, 2, 3));

            // Assert
            assertThat(plain(rendered.title().title())).contains("Mining Level Up");
            assertThat(plain(rendered.title().subtitle())).isEqualTo("Level 2 → 3");
            assertThat(rendered.priority()).isEqualTo(NotificationPriority.HIGH);
        }
    }

    @Nested
    class Sender {

        @Test
        void usesTheRealPresenterForAnOnlinePlayerAndReturnsAvailabilityStatus() {
            // Arrange
            var player = server.addPlayer("Recipient");
            BukkitNotificationSender sender = new BukkitNotificationSender(
                    new NotificationPresenter(null));
            Notification notification = new Notification.ReadyQuestsWelcome(2);

            // Act
            NotificationDeliveryResult delivered = sender.send(player.getUniqueId(), notification);

            // Assert
            assertThat(delivered).isEqualTo(NotificationDeliveryResult.DELIVERED);
            assertThat(MockBukkitMessages.plainMessage(player))
                    .contains("Welcome back, Recipient", "2 quests ready to complete");

            // Act
            NotificationDeliveryResult offline = sender.send(UUID.randomUUID(), notification);

            // Assert
            assertThat(offline).isEqualTo(NotificationDeliveryResult.UNAVAILABLE);
        }
    }

    private static String plain(Component component) {
        return component == null ? ""
                : PlainTextComponentSerializer.plainText().serialize(component);
    }
}
