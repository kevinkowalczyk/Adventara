package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardClaimUseCase;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/**
 * Starts the delivery of open reward claims when a quest was completed and after a login, which delivers
 * what an earlier attempt could not. The rewards arrive after the player's data was saved, so dependent
 * quests may unlock first.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RewardsListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final RewardClaimUseCase rewardClaims;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        deliverOpenClaims(event.getPlayer());
    }

    @Subscribe
    public void onPlayerLoaded(PlayerLoadedEvent event) {
        deliverOpenClaims(event.getPlayer());
    }

    /** A failure must not stop the completion or the login that published the event. */
    private void deliverOpenClaims(UUID player) {
        try {
            rewardClaims.deliverOpenClaims(player);
        } catch (RuntimeException exception) {
            log.error("Could not deliver the open reward claims of player {}", player, exception);
        }
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
