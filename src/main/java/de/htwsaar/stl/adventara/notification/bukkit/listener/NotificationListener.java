package de.htwsaar.stl.adventara.notification.bukkit.listener;

import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.notification.application.service.NotificationFactory;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.NotificationManager;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLoadedEvent;
import de.htwsaar.stl.adventara.notification.application.port.inbound.ReadyQuestWelcome;
import de.htwsaar.stl.adventara.quest.bukkit.menu.QuestDisplayNameResolver;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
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
    private final QuestDisplayNameResolver displayNameResolver;
    private final ReadyQuestWelcome welcomeNotifications;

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
    public void onPlayerLoaded(PlayerLoadedEvent event) {
        welcomeNotifications.welcome(event.getPlayer(), event.getGeneration());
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

    private String questKeyToName(String questKey) {
        return displayNameResolver.resolveKey(questKey);
    }

    private String objectiveKeyToName(String questKey, String objectiveKey) {
        return displayNameResolver.resolveObjective(questKey, objectiveKey);
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
