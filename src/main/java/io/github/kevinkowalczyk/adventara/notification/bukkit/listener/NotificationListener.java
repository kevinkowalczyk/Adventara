package io.github.kevinkowalczyk.adventara.notification.bukkit.listener;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.exploration.domain.events.StructureDiscoveredEvent;
import io.github.kevinkowalczyk.adventara.notification.application.service.NotificationFactory;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.NotificationManager;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.ReadyQuestWelcome;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestDisplayNameResolver;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.domain.events.AbilityUpgradeEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.events.LevelUpEvent;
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
                notificationFactory.structureDiscovered(event.type())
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
                        questIdToName(event.getQuestId()),
                        objectiveKeyToName(event.getQuestId(), event.getObjectiveKey()),
                        event.getCurrentProgress(),
                        event.getRequiredProgress(),
                        event.getQuestProgressMileStone())
        );
    }

    private String questIdToName(QuestId questId) {
        return displayNameResolver.resolveKey(questId);
    }

    private String objectiveKeyToName(QuestId questId, ObjectiveKey objectiveKey) {
        return displayNameResolver.resolveObjective(questId, objectiveKey);
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
