package io.github.kevinkowalczyk.adventara.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NotificationFactoryTest {

    private final NotificationFactory factory = new NotificationFactory();

    @Nested
    class AchievementUnlocked {

        @Test
        void createsOnlyNeutralData() {
            // Arrange
            String achievementName = "<red>Quest Expert";

            // Act
            Notification notification = factory.achievementUnlocked(achievementName, AchievementRank.GOLD);

            // Assert
            assertThat(notification).isEqualTo(
                    new Notification.AchievementUnlocked(achievementName, AchievementRank.GOLD));
            assertThat(notification.priority()).isEqualTo(NotificationPriority.HIGH);
            assertThat(notification.displayDuration()).isEqualTo(Notification.TITLE_DURATION);
        }
    }

    @Nested
    class CampaignAvailable {

        @Test
        void keepsTheConfiguredTemplateKeyAndPlainSubjectData() {
            // Arrange
            String campaignName = "The Old Keep";

            // Act
            Notification.ConfiguredTitle notification =
                    (Notification.ConfiguredTitle) factory.campaignAvailable(campaignName);

            // Assert
            assertThat(notification.key()).isEqualTo("campaign-available");
            assertThat(notification.subjectPlaceholder()).isEqualTo("campaign");
            assertThat(notification.displayName()).isEqualTo(campaignName);
            assertThat(notification.priority()).isEqualTo(NotificationPriority.NORMAL);
        }
    }
}
