package de.htwsaar.stl.adventara.quest.rewards.infrastructure.listener;

import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardGrantEntry;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardGrantReport;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardGrantRequest;
import de.htwsaar.stl.adventara.quest.rewards.application.port.inbound.RewardGrantService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Grants inline during quest completion so dependent quests unlock after the attempt finishes. */
@Component
@RequiredArgsConstructor
@Slf4j
public class RewardsListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final RewardGrantService rewardService;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        try {
            List<RewardGrantRequest> rewards = event.getQuest().getRewards().stream()
                    .map(reward -> new RewardGrantRequest(reward.getName(), reward.getAmount()))
                    .toList();
            RewardGrantReport report = rewardService.grantRewards(event.getPlayer(), rewards);
            logIncompleteEntries(event, report);
        } catch (RuntimeException exception) {
            log.error("Reward coordination failed for player {} and quest {}; no automatic retry",
                    event.getPlayer(), event.getQuest().getId(), exception);
        }
    }

    /** Logs every non-successful primary grant, including its explicit gold-nugget fallback. */
    private void logIncompleteEntries(QuestCompletedEvent event, RewardGrantReport report) {
        for (RewardGrantEntry entry : report.entries()) {
            if (entry.result().status() == RewardDeliveryStatus.SUCCESS) {
                continue;
            }
            log.warn("Reward delivery {}: player {}, quest {}, entry {} ({} x{}), primary {}: {}, "
                            + "gold-nugget fallback {}; no automatic retry",
                    report.status(), event.getPlayer(), event.getQuest().getId(), entry.index(),
                    entry.reward().type(), entry.reward().amount(), entry.result().status(),
                    entry.result().detail(), entry.fallback());
        }
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
