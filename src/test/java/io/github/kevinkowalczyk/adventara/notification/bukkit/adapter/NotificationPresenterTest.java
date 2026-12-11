package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title.TitleNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.messages.MessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NotificationPresenterTest {

    private final MessageService messages = mock(MessageService.class);
    private final NotificationPresenter presenter = new NotificationPresenter(messages);

    @Nested
    class Achievement {

        @Test
        void keepsTheNameUnparsedAndResolvesTheConfiguredRankComponent() {
            // Arrange
            String path = "notifications.achievement-unlocked.";
            when(messages.getMessage(path + "ranks.gold")).thenReturn(Component.text("Gold"));
            when(messages.getMessage(eq(path + "title"), any(TagResolver.class), any(TagResolver.class)))
                    .thenAnswer(invocation -> MiniMessage.miniMessage().deserialize(
                            "Achievement Unlocked", invocation.<TagResolver>getArgument(1), invocation.<TagResolver>getArgument(2)));
            when(messages.getMessage(eq(path + "subtitle"), any(TagResolver.class), any(TagResolver.class)))
                    .thenAnswer(invocation -> MiniMessage.miniMessage().deserialize(
                            "<achievement> · <rank>", invocation.<TagResolver>getArgument(1), invocation.<TagResolver>getArgument(2)));
            Notification notification = new Notification.AchievementUnlocked(
                    "<red>Quest Expert", AchievementRank.GOLD);

            // Act
            TitleNotification rendered = (TitleNotification) presenter.render(notification);
            String subtitle = PlainTextComponentSerializer.plainText().serialize(rendered.title().subtitle());

            // Assert
            assertThat(subtitle).isEqualTo("<red>Quest Expert · Gold");
            verify(messages).getMessage(path + "ranks.gold");
            verify(messages).getSound(path + "sound.type");
            verify(messages).getFloat(path + "sound.volume", 0.5f);
            verify(messages).getFloat(path + "sound.pitch", 1.0f);
        }
    }

    @Nested
    class StructureTitle {

        @Test
        void formatsTheSubjectAndUsesItsConfiguredTemplate() {
            // Arrange
            String path = "notifications.structure-discovered.";
            when(messages.getMessage(eq(path + "title"), any(TagResolver.class)))
                    .thenReturn(Component.text("Structure Discovered"));
            when(messages.getMessage(eq(path + "subtitle"), any(TagResolver.class)))
                    .thenAnswer(invocation -> MiniMessage.miniMessage().deserialize(
                            "<structure>", invocation.<TagResolver>getArgument(1)));
            Notification notification = new Notification.ConfiguredTitle(
                    "structure-discovered", "structure", StructureType.ANCIENT_CITY.name(),
                    NotificationPriority.NORMAL);

            // Act
            TitleNotification rendered = (TitleNotification) presenter.render(notification);

            // Assert
            assertThat(PlainTextComponentSerializer.plainText()
                    .serialize(rendered.title().subtitle())).isEqualTo("Ancient City");
            verify(messages).getSound(path + "sound.type");
            verify(messages).getFloat(path + "sound.volume", 0.5f);
            verify(messages).getFloat(path + "sound.pitch", 1.0f);
        }
    }

    @Nested
    class CampaignTitle {

        @Test
        void keepsTheSubjectLiteralAndMatchesTheReservedTitleTime() {
            // Arrange
            String path = "notifications.campaign-available.";
            when(messages.getMessage(eq(path + "title"), any(TagResolver.class)))
                    .thenReturn(Component.text("Campaign Unlocked"));
            when(messages.getMessage(eq(path + "subtitle"), any(TagResolver.class)))
                    .thenAnswer(invocation -> MiniMessage.miniMessage().deserialize(
                            "<campaign>", invocation.<TagResolver>getArgument(1)));
            Notification notification = new Notification.ConfiguredTitle(
                    "campaign-available", "campaign", "<red>The Old Keep", NotificationPriority.NORMAL);

            // Act
            TitleNotification rendered = (TitleNotification) presenter.render(notification);

            // Assert
            assertThat(PlainTextComponentSerializer.plainText()
                    .serialize(rendered.title().subtitle())).isEqualTo("<red>The Old Keep");
            assertThat(rendered.displayDuration()).isEqualTo(notification.displayDuration());
            verify(messages).getSound(path + "sound.type");
            verify(messages).getFloat(path + "sound.volume", 0.5f);
            verify(messages).getFloat(path + "sound.pitch", 1.0f);
        }
    }
}
