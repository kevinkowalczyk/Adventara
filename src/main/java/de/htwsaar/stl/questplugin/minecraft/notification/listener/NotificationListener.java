package de.htwsaar.stl.questplugin.minecraft.notification.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignActivatedEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignAvailableEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.questplugin.events.PlayerLeftEvent;
import de.htwsaar.stl.questplugin.events.abilities.AbilityUpgradeEvent;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import de.htwsaar.stl.questplugin.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.questplugin.events.status.QuestActivatedEvent;
import de.htwsaar.stl.questplugin.events.status.QuestCompletedEvent;
import de.htwsaar.stl.questplugin.events.status.QuestReadyEvent;
import de.htwsaar.stl.questplugin.events.status.QuestUnlockedEvent;
import de.htwsaar.stl.questplugin.minecraft.notification.NotificationManager;
import de.htwsaar.stl.questplugin.minecraft.notification.factory.NotificationFactory;
import de.htwsaar.stl.questplugin.quest.database.QuestsDao;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final NotificationManager notificationManager;
    private final NotificationFactory notificationFactory;
    private final CampaignRepository campaignRepository;
    private final QuestsDao questsDao;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onLevelUp(LevelUpEvent event) {
        notificationManager.enqueue(
                event.getPlayer(),
                notificationFactory.levelUp(
                        event.getSkillType(),
                        event.getOldLevel(),
                        event.getNewLevel()
                )
        );
    }

    @Subscribe
    public void onAbilityUpgrade(AbilityUpgradeEvent event) {
        notificationManager.enqueue(
                event.getPlayer(),
                notificationFactory.abilityUpgraded(
                        event.getAbility(),
                        event.getBefore().value(),
                        event.getAfter().value()
                )
        );
    }

    @Subscribe
    public void onPlayerLeave(PlayerLeftEvent event) {
        notificationManager.clearPlayerNotifications(
                event.getPlayer()
        );
    }

    @Subscribe
    public void onMilestoneReached(ObjectiveProgressMilestoneEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.milestoneReached(
                        questName(event.getQuestKey()),
                        event.getObjectiveTitle(),
                        event.getCurrentProgress(),
                        event.getRequiredProgress(),
                        event.getQuestProgressMileStone())
        );
    }

    @Subscribe
    public void oneQuestReadyEvent(QuestReadyEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.questReady(questName(
                                event.getQuestKey()
                        )
                )
        );
    }

    @Subscribe
    public void onQuestCompletedEvent(QuestCompletedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.questCompleted(questName(
                        event.getQuest().getName())
                )
        );
    }
    @Subscribe
    public void onQuestUnlockedEvent(QuestUnlockedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.questUnlocked(questName(
                        event.getQuestName())
                )
        );
    }

    @Subscribe
    public void onActivateQuestEvent(QuestActivatedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.questActivate(questName(
                        event.getQuestKey())
                )
        );
    }

    @Subscribe
    public void onCampaignAvailable(CampaignAvailableEvent event) {
        notificationManager.enqueue(
                event.getPlayer(),
                notificationFactory.campaignAvailable(campaignName(event.getCampaignId()))
        );
    }

    @Subscribe
    public void onCampaignActivated(CampaignActivatedEvent event) {
        notificationManager.enqueue(
                event.getPlayer(),
                notificationFactory.campaignActivated(campaignName(event.getCampaignId()))
        );
    }

    @Subscribe
    public void onCampaignCompleted(CampaignCompletedEvent event) {
        notificationManager.enqueue(
                event.getPlayer(),
                notificationFactory.campaignCompleted(campaignName(event.getCampaignId()))
        );
    }

    private String questName(String questKey) {
        return questsDao.getQuest(questKey)
                .map(Quest::getName)
                .orElse(questKey);
    }

    private String campaignName(String campaignId) {
        return campaignRepository.findById(campaignId)
                .map(Campaign::getName)
                .filter(name -> !name.isBlank())
                .orElse(campaignId);
    }
}
