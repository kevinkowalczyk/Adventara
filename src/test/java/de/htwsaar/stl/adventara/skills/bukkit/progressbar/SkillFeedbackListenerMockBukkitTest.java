package de.htwsaar.stl.adventara.skills.bukkit.progressbar;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.events.ExperienceGainEvent;
import de.htwsaar.stl.adventara.skills.domain.experience.Experience;
import de.htwsaar.stl.adventara.skills.domain.model.LevelUpResult;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitMessages;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.RecordingBossBarTracker;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;

class SkillFeedbackListenerMockBukkitTest extends MockBukkitTestBase {

    @Test
    void levelUpEventSendsPlayerFeedbackQueuesBossbarAndQuitRemovesState() {
        var player = server.addPlayer("Miner");
        var subscriptions = new GreenrobotDomainEventSubscriptions(new EventBus());
        RecordingBossBarTracker tracker = new RecordingBossBarTracker();
        SkillFeedbackListener listener = new SkillFeedbackListener(subscriptions, plugin, tracker);
        ExperienceGainEvent event = new ExperienceGainEvent(player.getUniqueId(), 200,
                SkillType.MINING, XpSource.BLOCK_BREAK, new LevelUpResult(1, 3,
                        Experience.fromWholeXp(20), Experience.fromWholeXp(100)));

        listener.onExperienceGain(event);
        server.getScheduler().performTicks(2);

        assertThat(MockBukkitMessages.plainMessage(player)).contains("Level up!", "Now Level 3");
        assertThat(tracker.updates()).containsExactly(event);
        listener.onPlayerLeave(new PlayerLeftEvent(player.getUniqueId()));
        assertThat(tracker.removed()).containsExactly(player.getUniqueId());
    }

    @Test
    void listenerRegistersAndUnregistersWithTheRealEventBusAdapter() {
        EventBus eventBus = new EventBus();
        GreenrobotDomainEventSubscriptions subscriptions =
                new GreenrobotDomainEventSubscriptions(eventBus);
        SkillFeedbackListener listener = new SkillFeedbackListener(subscriptions, plugin,
                new RecordingBossBarTracker());

        listener.registerEventHandlers();
        assertThat(eventBus.isRegistered(listener)).isTrue();
        listener.unregisterEventHandlers();
        assertThat(eventBus.isRegistered(listener)).isFalse();
    }
}
