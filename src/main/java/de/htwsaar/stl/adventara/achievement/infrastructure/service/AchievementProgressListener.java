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
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.QUEST_COMPLETED, event.getQuest().getId(), false);
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.QUEST_CATEGORY_COMPLETED,
                event.getQuest().getQuestType().name(), false);
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.FIGHTING_QUEST_COMPLETED, "*", false);
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.WOOD_QUEST_COMPLETED, "*", false);
    }
    @Subscribe public void campaignCompleted(de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignCompletedEvent event) {
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.CAMPAIGN_COMPLETED, event.getCampaignId(), false);
    }

    @Subscribe public void levelUp(de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent event) {
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.SKILL_LEVEL, event.getSkillType().name(), false);
    }

    @Subscribe public void discovered(de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent event) {
        achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.STRUCTURE_DISCOVERED, event.getType().name(), false);
    }
    @Subscribe public void blockBroken(de.htwsaar.stl.adventara.quest.domain.events.progress.BlockBrokenEvent event) {
        if (event.getPlayer() != null) event.getTargetType().ifPresent(target ->
                achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.BLOCK_BROKEN, target.name(), true));
    }

    @Subscribe public void entityKilled(de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent event) {
        if (event.getPlayer() != null) event.getTargetType().ifPresent(target ->
                achievements.requirementChanged(event.getPlayer(), AchievementRequirementType.ENTITY_KILLED, target.name(), true));
    }
}
