package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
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
                event.getPlayer(),
                new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                        new AchievementTarget.QuestId(questId)), questId, 1);
        if (quest.getQuestType() != null) {
            achievements.observeSource(event.getPlayer(),
                    new AchievementProgressKey(AchievementRequirementType.QUEST_CATEGORY_COMPLETED,
                            new AchievementTarget.QuestCategory(quest.getQuestType())), questId, 1);
        }
        if (quest.getQuestType() == QuestType.FIGHTING) {
            achievements.observeSource(event.getPlayer(),
                    new AchievementProgressKey(AchievementRequirementType.FIGHTING_QUEST_COMPLETED,
                            AchievementTarget.All.INSTANCE), questId, 1);
        }
        boolean requiresWood = quest.getObjectives().stream().anyMatch(objective ->
                objective instanceof ProgressObjective progress
                        && progress.target() == QuestTargetType.WOOD);
        if (requiresWood) {
            achievements.observeSource(
                    event.getPlayer(),
                    new AchievementProgressKey(AchievementRequirementType.WOOD_QUEST_COMPLETED,
                            AchievementTarget.All.INSTANCE), questId, 1);
        }
    }

    @Subscribe
    public void campaignCompleted(CampaignCompletedEvent event) {
        achievements.observeSource(event.getPlayer(),
                new AchievementProgressKey(AchievementRequirementType.CAMPAIGN_COMPLETED,
                        new AchievementTarget.CampaignId(event.getCampaignId())),
                event.getCampaignId(), 1);
    }

    @Subscribe
    public void levelUp(LevelUpEvent event) {
        achievements.observeSource(event.getPlayer(),
                new AchievementProgressKey(AchievementRequirementType.SKILL_LEVEL,
                        new AchievementTarget.Skill(event.getSkillType())),
                event.getSkillType().name(), event.getNewLevel());
    }

    @Subscribe
    public void discovered(StructureDiscoveredEvent event) {
        achievements.observeSource(event.getPlayer(),
                new AchievementProgressKey(AchievementRequirementType.STRUCTURE_DISCOVERED,
                        new AchievementTarget.Structure(event.getType())),
                event.getWorld() + ":" + event.getType().name() + ":" + event.getStructureKey(), 1);
    }

    @Subscribe
    public void blockBroken(BlockBrokenEvent event) {
        if (event.getPlayer() != null) {
            event.getTargetType().ifPresent(target -> achievements.recordAction(event.getPlayer(),
                    new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                            new AchievementTarget.Block(target))));
        }
    }

    @Subscribe
    public void entityKilled(EntityKillEvent event) {
        if (event.getPlayer() != null) {
            event.getTargetType().ifPresent(target -> achievements.recordAction(event.getPlayer(),
                    new AchievementStatisticKey(ActionStatisticType.ENTITY_KILLED,
                            new AchievementTarget.Entity(target))));
        }
    }
}
