package de.htwsaar.stl.adventara.notification.bukkit.listener;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignActivatedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignAvailableEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.notification.application.service.NotificationFactory;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.NotificationManager;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.quest.bukkit.menu.QuestDisplayNameResolver;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestActivatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestUnlockedEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.events.AbilityUpgradeEvent;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final NotificationManager notificationManager;
    private final NotificationFactory notificationFactory;
    private final CampaignRepository campaignRepository;
    private final QuestDisplayNameResolver displayNameResolver;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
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
    public void onStructureDiscovered(StructureDiscoveredEvent event) {
        notificationManager.enqueue(
                event.getPlayer(),
                notificationFactory.structureDiscovered(event.getType())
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
                        questKeyToName(event.getQuestKey()),
                        objectiveKeyToName(event.getQuestKey(), event.getObjectiveKey()),
                        event.getCurrentProgress(),
                        event.getRequiredProgress(),
                        event.getQuestProgressMileStone())
        );
    }

    @Subscribe
    public void onQuestReadyEvent(QuestReadyEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.questReady(questKeyToName(
                                event.getQuestKey()
                        )
                )
        );
    }

    @Subscribe
    public void onQuestCompletedEvent(QuestCompletedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.questCompleted(questKeyToName(
                        event.getQuest().getId())
                )
        );
    }

    @Subscribe
    public void onQuestUnlockedEvent(QuestUnlockedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.questUnlocked(questKeyToName(
                        event.getQuestKey())
                )
        );
    }

    @Subscribe
    public void onActivateQuestEvent(QuestActivatedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                notificationFactory.questActivate(questKeyToName(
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

    private String questKeyToName(String questKey) {
        return displayNameResolver.resolveKey(questKey);
    }

    private String objectiveKeyToName(String questKey, String objectiveKey) {
        return displayNameResolver.resolveObjective(questKey, objectiveKey);
    }

    private String campaignName(String campaignId) {
        return campaignRepository.findById(campaignId)
                .map(Campaign::getName)
                .filter(name -> !name.isBlank())
                .orElse(campaignId);
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
