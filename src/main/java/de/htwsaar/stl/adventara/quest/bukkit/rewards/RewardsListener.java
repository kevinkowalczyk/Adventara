package de.htwsaar.stl.adventara.quest.bukkit.rewards;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class RewardsListener {

    private final EventBus eventBus;
    private final RewardsGranter rewardsGranter;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        rewardsGranter.grantRewards(event.getPlayer(), event.getQuest());
    }
}