package io.github.kevinkowalczyk.adventara.questui.bukkit.menu;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.quest.domain.events.reward.RewardDeliveryFinishedEvent;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestMenuTexts;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Tells the player whether all rewards of a completed quest arrived. */
@Component
@RequiredArgsConstructor
public class RewardFeedbackListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final PlatformTaskScheduler taskScheduler;
    private final QuestDisplayNameResolver displayNames;
    private final MenuFeedback feedback;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onRewardDeliveryFinished(RewardDeliveryFinishedEvent event) {
        taskScheduler.executeForPlayer(event.getPlayer(), () -> show(event));
    }

    private void show(RewardDeliveryFinishedEvent event) {
        Player player = Bukkit.getPlayer(event.getPlayer());
        if (player == null) {
            return;
        }
        String name = displayNames.resolveKey(event.getQuestId());
        if (event.isComplete()) {
            feedback.success(player, QuestMenuTexts.CLAIMED.formatted(name));
        } else {
            feedback.error(player, QuestMenuTexts.CLAIMED_PARTLY.formatted(name));
        }
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
