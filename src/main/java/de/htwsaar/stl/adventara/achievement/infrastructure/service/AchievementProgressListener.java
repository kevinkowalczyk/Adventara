package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementProgressListener {
    private final AchievementService achievements;
    private final EventBus events;

    @PostConstruct
    public void init() {
        events.register(this);
    }

    @PreDestroy
    public void destroy() {
        events.unregister(this);
    }

    @Subscribe
    public void questCompleted(QuestCompletedEvent event) {
        var quest = event.getQuest();
        String questId = quest.getId();
        achievements.observeSource(
                event.getPlayer(), AchievementRequirementType.QUEST_COMPLETED, questId, questId, 1);
        if (quest.getQuestType() != null) {
            achievements.observeSource(event.getPlayer(),
                    AchievementRequirementType.QUEST_CATEGORY_COMPLETED,
                    quest.getQuestType().name(), questId, 1);
        }
        if (quest.getQuestType() == QuestType.FIGHTING) {
            achievements.observeSource(event.getPlayer(),
                    AchievementRequirementType.FIGHTING_QUEST_COMPLETED, "*", questId, 1);
        }
        boolean requiresWood = quest.getObjectives().stream().anyMatch(objective ->
                objective instanceof ProgressObjective progress
                        && progress.target() == QuestTargetType.WOOD);
        if (requiresWood) {
            achievements.observeSource(
                    event.getPlayer(), AchievementRequirementType.WOOD_QUEST_COMPLETED,
                    "*", questId, 1);
        }
    }

    @Subscribe
    public void campaignCompleted(CampaignCompletedEvent event) {
        achievements.observeSource(event.getPlayer(), AchievementRequirementType.CAMPAIGN_COMPLETED,
                event.getCampaignId(), event.getCampaignId(), 1);
    }

    @Subscribe
    public void levelUp(LevelUpEvent event) {
        achievements.observeSource(event.getPlayer(), AchievementRequirementType.SKILL_LEVEL,
                event.getSkillType().name(), event.getSkillType().name(), event.getNewLevel());
    }

    @Subscribe
    public void discovered(StructureDiscoveredEvent event) {
        achievements.observeSource(event.getPlayer(),
                AchievementRequirementType.STRUCTURE_DISCOVERED, event.getType().name(),
                event.getWorld() + ":" + event.getType().name() + ":" + event.getStructureKey(), 1);
    }

    @Subscribe
    public void blockBroken(BlockBrokenEvent event) {
        if (event.getPlayer() != null) {
            event.getTargetType().ifPresent(target -> achievements.requirementChanged(
                    event.getPlayer(), AchievementRequirementType.BLOCK_BROKEN,
                    target.name(), true));
        }
    }

    @Subscribe
    public void entityKilled(EntityKillEvent event) {
        if (event.getPlayer() != null) {
            event.getTargetType().ifPresent(target -> achievements.requirementChanged(
                    event.getPlayer(), AchievementRequirementType.ENTITY_KILLED,
                    target.name(), true));
        }
    }
}
