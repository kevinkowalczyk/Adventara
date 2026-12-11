package io.github.kevinkowalczyk.adventara.achievement.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.QuestAchievementTraits;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementProgressRecorder;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.exploration.domain.events.StructureDiscoveredEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.domain.events.LevelUpEvent;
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
        QuestId questId = event.getQuestId();
        achievements.observeSource(
                event.getPlayer(),
                new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                        new AchievementTarget.QuestId(questId.value())), questId.value(), 1);
        questCatalog.getQuest(questId).ifPresent(quest -> observeQuestTraits(event.getPlayer(), quest));
    }

    /** Category, fighting and wood achievements depend on the completed quest's definition. */
    private void observeQuestTraits(UUID player, Quest quest) {
        QuestId questId = quest.id();
        if (quest.questType() != null) {
            achievements.observeSource(player,
                    new AchievementProgressKey(AchievementRequirementType.QUEST_CATEGORY_COMPLETED,
                            new AchievementTarget.QuestCategory(quest.questType())), questId.value(), 1);
        }
        if (QuestAchievementTraits.isFighting(quest)) {
            achievements.observeSource(player,
                    new AchievementProgressKey(AchievementRequirementType.FIGHTING_QUEST_COMPLETED,
                            AchievementTarget.All.INSTANCE), questId.value(), 1);
        }
        if (QuestAchievementTraits.requiresWood(quest)) {
            achievements.observeSource(
                    player,
                    new AchievementProgressKey(AchievementRequirementType.WOOD_QUEST_COMPLETED,
                            AchievementTarget.All.INSTANCE), questId.value(), 1);
        }
    }

    @Subscribe
    public void campaignCompleted(CampaignCompletedEvent event) {
        achievements.observeSource(event.getPlayer(),
                new AchievementProgressKey(AchievementRequirementType.CAMPAIGN_COMPLETED,
                        new AchievementTarget.CampaignId(event.getCampaignId().value())),
                event.getCampaignId().value(), 1);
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
                        new AchievementTarget.Structure(event.type())),
                event.world() + ":" + event.type().name() + ":" + event.structureKey(), 1);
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
