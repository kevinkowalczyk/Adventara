package de.htwsaar.stl.adventara.notification.bukkit.factory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.notification.bukkit.NotificationPriority;
import de.htwsaar.stl.adventara.notification.bukkit.messages.MessageService;
import de.htwsaar.stl.adventara.notification.bukkit.title.TitleNotification;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class AchievementNotificationFactoryTest {
    @Test
    void achievement_ShouldUseHighPriorityAndTreatTheConfiguredNameAsPlainText() {
        MessageService messages = mock(MessageService.class);
        String path = "notifications.achievement-unlocked.";
        when(messages.getMessage(path + "ranks.gold")).thenReturn(Component.text("Gold"));
        when(messages.getMessage(eq(path + "title"), any(TagResolver.class), any(TagResolver.class)))
                .thenAnswer(invocation -> MiniMessage.miniMessage().deserialize("Achievement Unlocked",
                        invocation.<TagResolver>getArgument(1), invocation.<TagResolver>getArgument(2)));
        when(messages.getMessage(eq(path + "subtitle"), any(TagResolver.class), any(TagResolver.class)))
                .thenAnswer(invocation -> MiniMessage.miniMessage().deserialize("<achievement> · <rank>",
                        invocation.<TagResolver>getArgument(1), invocation.<TagResolver>getArgument(2)));

        var notification = (TitleNotification) new NotificationFactory(messages).achievementUnlocked("<red>Quest Expert", AchievementRank.GOLD);

        assertThat(notification.priority()).isEqualTo(NotificationPriority.HIGH);
        assertThat(PlainTextComponentSerializer.plainText().serialize(notification.title().subtitle()))
                .isEqualTo("<red>Quest Expert · Gold");
    }
}
