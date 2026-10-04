package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementProgressListener {
    private final AchievementService achievements;
    private final EventBus events;

    @PostConstruct public void init() { events.register(this); }
    @PreDestroy public void destroy() { events.unregister(this); }

    @Subscribe public void questCompleted(QuestCompletedEvent event) {
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.QUEST_COMPLETED, "*", false);
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.FIGHTING_QUEST_COMPLETED, "*", false);
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.WOOD_QUEST_COMPLETED, "*", false);
    }
}
