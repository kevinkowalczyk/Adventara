package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantEntry;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantReport;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardGrantUseCase;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.Optional;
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

    private final RewardGrantUseCase rewardService;

    private final QuestCatalogQuery questCatalog;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        Optional<Quest> quest = questCatalog.getQuest(event.getQuestId());

        if (quest.isEmpty()) {
            log.warn("No rewards granted to player {}: quest definition {} is not loaded",
                    event.getPlayer(), event.getQuestId());
            return;
        }

        try {
            RewardGrantReport report = rewardService.grantRewards(event.getPlayer(), quest.get().rewards());
            logIncompleteEntries(event, report);
        } catch (RuntimeException exception) {
            log.error("Reward coordination failed for player {} and quest {}; no automatic retry",
                    event.getPlayer(), event.getQuestId(), exception);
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
                    report.status(), event.getPlayer(), event.getQuestId(), entry.index(),
                    entry.reward().name(), entry.reward().amount(), entry.result().status(),
                    entry.result().detail(), entry.fallback());
        }
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
