package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.application.port.inbound.AchievementProgressRecorder;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementProgressListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final AchievementProgressRecorder achievements;
    private final QuestCatalogQuery questCatalog;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void questCompleted(QuestCompletedEvent event) {
        String questId = event.getQuestKey();
        achievements.observeSource(
                event.getPlayer(),
                new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                        new AchievementTarget.QuestId(questId)), questId, 1);
        questCatalog.getQuest(questId).ifPresent(quest -> observeQuestTraits(event.getPlayer(), quest));
    }

    /** Category, fighting and wood achievements depend on the completed quest's definition. */
    private void observeQuestTraits(UUID player, Quest quest) {
        String questId = quest.id();
        if (quest.questType() != null) {
            achievements.observeSource(player,
                    new AchievementProgressKey(AchievementRequirementType.QUEST_CATEGORY_COMPLETED,
                            new AchievementTarget.QuestCategory(quest.questType())), questId, 1);
        }
        if (quest.questType() == QuestType.FIGHTING) {
            achievements.observeSource(player,
                    new AchievementProgressKey(AchievementRequirementType.FIGHTING_QUEST_COMPLETED,
                            AchievementTarget.All.INSTANCE), questId, 1);
        }
        boolean requiresWood = quest.objectives().stream().anyMatch(objective ->
                objective instanceof BlockTagObjective blocks
                        && blocks.tag().equals(new BlockTagKey("minecraft:logs")));
        if (requiresWood) {
            achievements.observeSource(
                    player,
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
        achievements.recordBlockAction(event.getPlayer(), event.getSource());
    }

    @Subscribe
    public void entityKilled(EntityKillEvent event) {
        achievements.recordAction(event.getPlayer(),
                new AchievementStatisticKey(ActionStatisticType.ENTITY_KILLED,
                        new AchievementTarget.Entity(event.getSource())));
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
