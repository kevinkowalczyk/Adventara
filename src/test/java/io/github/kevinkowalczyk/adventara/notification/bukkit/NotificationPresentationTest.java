package io.github.kevinkowalczyk.adventara.notification.bukkit;

import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.AbilityChatNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.ReadyQuestsWelcomeNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.QuestChatNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title.TitleNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title.GuidedTitleNotification;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationPresentationTest {

    @Nested
    class QuestChat {

        @ParameterizedTest
        @CsvSource({"5,10,50,5", "15,10,100,10", "-1,10,0,0", "0,0,0,0", "5,-1,0,0"})
        void clampsTheBarAndSafelyHandlesInvalidTargets(int current, int required,
                                                        int percentage, int filled) {
            // Arrange
            QuestChatNotification notification = new QuestChatNotification("First Steps", "Break stone",
                    current, required, QuestProgressMileStone.HALF, NotificationPriority.LOW);

            // Act
            String message = PlainTextComponentSerializer.plainText().serialize(notification.message());

            // Assert
            assertThat(message).contains("First Steps", "Break stone", " · " + percentage + "%");
            assertThat(message.chars().filter(character -> character == '█').count()).isEqualTo(filled);
            assertThat(message.chars().filter(character -> character == '░').count()).isEqualTo(10 - filled);
            assertThat(message).doesNotContain("\n\n");
        }
    }

    @Nested
    class AbilityChat {

        @Test
        void usesReadableNamesAndCompactValueChanges() {
            // Arrange
            AbilityChatNotification notification = new AbilityChatNotification(AbilityType.DOUBLE_DROP_CHANCE,
                    0.1, 0.2, NotificationPriority.NORMAL);

            // Act
            String message = PlainTextComponentSerializer.plainText().serialize(notification.message());

            // Assert
            assertThat(message).contains("Double Drop Chance upgraded", "→").doesNotContain("DOUBLE_DROP_CHANCE");
            assertThat(message.lines().count()).isEqualTo(2);
            assertThat(notification.displayDuration()).isPositive();
        }
    }

    @Nested
    class Title {

        @Test
        void reservesTimeForBothFadesAndTheStayDuration() {
            // Arrange
            TitleNotification notification = new TitleNotification(Component.text("Completed"),
                    Component.text("First Steps"), null, 0, 0, NotificationPriority.HIGH);

            // Assert
            var times = notification.title().times();
            assertThat(notification.displayDuration()).isEqualTo(times.fadeIn().plus(times.stay()).plus(times.fadeOut()));
            assertThat(notification.displayDuration()).isEqualTo(Duration.ofMillis(2400));
        }
    }

    @Nested
    class ReadyQuestsWelcome {

        @ParameterizedTest
        @CsvSource({"1,1 quest ready to complete!", "5,5 quests ready to complete!"})
        void usesNaturalGrammarAndLinksToTheJournal(int count, String summary) {
            // Arrange
            ReadyQuestsWelcomeNotification notification = new ReadyQuestsWelcomeNotification(count);

            // Act
            Component message = notification.message("Alex");

            // Assert
            assertThat(PlainTextComponentSerializer.plainText().serialize(message))
                    .contains("Welcome back, Alex!", summary, "claim your rewards");
            assertThat(message.children().getLast().clickEvent())
                    .isEqualTo(net.kyori.adventure.text.event.ClickEvent.runCommand("/quests"));
        }
    }

    @Nested
    class GuidedTitle {

        @Test
        void keepsTitleTimingAndPriorityWithASeparateHint() {
            // Arrange
            TitleNotification title = new TitleNotification(Component.text("Campaign completed"),
                    Component.text("Ashwood Alarm"), null, 0, 0, NotificationPriority.HIGH);
            String hint = "Open Campaigns to choose your next adventure.";

            // Act
            GuidedTitleNotification notification = new GuidedTitleNotification(title, hint);

            // Assert
            assertThat(notification.guidance()).isEqualTo(hint);
            assertThat(notification.priority()).isEqualTo(title.priority());
            assertThat(notification.displayDuration()).isEqualTo(title.displayDuration());
            assertThat(title.title().subtitle()).isEqualTo(Component.text("Ashwood Alarm"));
        }
    }
}
