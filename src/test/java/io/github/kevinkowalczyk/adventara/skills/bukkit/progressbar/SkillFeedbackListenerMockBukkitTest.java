package io.github.kevinkowalczyk.adventara.skills.bukkit.progressbar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.domain.events.ExperienceGainEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import io.github.kevinkowalczyk.adventara.skills.domain.model.LevelUpResult;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitMessages;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingBossBarTracker;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SkillFeedbackListenerMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class LevelUpFeedback {

        @Test
        void sendsPlayerFeedbackQueuesBossbarAndQuitRemovesState() {
            // Arrange
            var player = server.addPlayer("Miner");
            var subscriptions = new GreenrobotDomainEventSubscriptions(new EventBus());
            RecordingBossBarTracker tracker = new RecordingBossBarTracker();
            SkillFeedbackListener listener = new SkillFeedbackListener(subscriptions, plugin, tracker);
            ExperienceGainEvent event = new ExperienceGainEvent(player.getUniqueId(), 200,
                    SkillType.MINING, XpSource.BLOCK_BREAK, new LevelUpResult(1, 3,
                            Experience.fromWholeXp(20), Experience.fromWholeXp(100)));

            // Act
            listener.onExperienceGain(event);
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(MockBukkitMessages.plainMessage(player)).contains("Level up!", "Now Level 3");
            assertThat(tracker.updates()).containsExactly(event);

            // Act
            listener.onPlayerLeave(new PlayerLeftEvent(player.getUniqueId()));

            // Assert
            assertThat(tracker.removed()).containsExactly(player.getUniqueId());
        }
    }

    @Nested
    class EventRegistration {

        @Test
        void registersAndUnregistersWithTheRealEventBusAdapter() {
            // Arrange
            EventBus eventBus = new EventBus();
            GreenrobotDomainEventSubscriptions subscriptions =
                    new GreenrobotDomainEventSubscriptions(eventBus);
            SkillFeedbackListener listener = new SkillFeedbackListener(subscriptions, plugin,
                    new RecordingBossBarTracker());

            // Act
            listener.registerEventHandlers();

            // Assert
            assertThat(eventBus.isRegistered(listener)).isTrue();

            // Act
            listener.unregisterEventHandlers();

            // Assert
            assertThat(eventBus.isRegistered(listener)).isFalse();
        }
    }
}
