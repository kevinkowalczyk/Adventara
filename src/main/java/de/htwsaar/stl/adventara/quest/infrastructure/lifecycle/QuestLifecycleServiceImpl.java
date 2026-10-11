package de.htwsaar.stl.adventara.quest.infrastructure.lifecycle;

import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.quest.domain.events.status.NpcInteractionEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestActivatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestInteractionEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestUnlockedEvent;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.AcceptanceResult;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestRequirementEvaluator;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuestLifecycleServiceImpl implements QuestLifecycleService {

    private final DomainEventSubscriptions eventSubscriptions;

    private final SkillProgressionService skillService;
    private final QuestStatusService statusService;
    private final QuestProgressService progressService;
    private final QuestService questService;
    private final CampaignService campaignService;
    private final DomainEventPublisher eventPublisher;
    private final QuestRequirementEvaluator requirementEvaluator =
            new QuestRequirementEvaluator();

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onQuestReadyEvent(QuestReadyEvent event) {
        readyQuest(event.getPlayer(), event.getQuestKey());
    }

    @Subscribe
    public void onQuestInteraction(QuestInteractionEvent event) {
        UUID player = event.getPlayer();
        String questKey = event.getQuestKey();

        QuestStatus questStatus = statusService.getQuestStatus(player, questKey);

        if (questStatus == null) {
            return; // unknown quest or player data not loaded
        }

        switch (questStatus) {
            case UNLOCKED -> activateQuest(player, questKey);
            case READY -> completeQuest(player, questKey);
            default -> { /* do nothing */}
        }
    }

    @Subscribe
    public void onNpcInteraction(NpcInteractionEvent event) {
        unlockQuestFromNpc(
                event.getPlayer(),
                event.getQuestKey(),
                event.getNpcId()
        );
    }

    @Override
    public void activateQuest(UUID player, String questKey) {

        QuestStatus current = statusService.getQuestStatus(player, questKey);

        if (current != QuestStatus.UNLOCKED) {
            return;
        }

        statusService.updateStatus(
                player,
                questKey,
                QuestStatus.ACTIVE
        );

        progressService.createProgress(
                player, questKey
        );

        eventPublisher.publish(
                new QuestActivatedEvent(
                        player, questKey
                )
        );
    }

    @Override
    public AcceptanceResult acceptQuestFromDialogue(UUID player, String questKey) {
        QuestStatus current = statusService.getQuestStatus(player, questKey);

        if (current == null) {
            return AcceptanceResult.QUEST_NOT_FOUND;
        }

        switch (current) {
            case UNLOCKED -> {
                activateQuest(player, questKey);
                return AcceptanceResult.UNLOCKED;
            }
            case ACTIVE -> {
                return AcceptanceResult.ALREADY_ACTIVE;
            }
            case READY -> {
                return AcceptanceResult.ALREADY_READY;
            }
            case COMPLETED -> {
                return AcceptanceResult.ALREADY_COMPLETED;
            }
        }

        unlockQuest(player, questKey);
        activateQuest(player, questKey);

        return AcceptanceResult.UNLOCKED;
    }

    @Override
    public void readyQuest(UUID player, String questKey) {
        QuestStatus current = statusService.getQuestStatus(player, questKey);

        if (current == null) {
            return;
        }

        if (current != QuestStatus.ACTIVE) {
            return;
        }

        statusService.updateStatus(player, questKey, QuestStatus.READY);
        progressService.deleteProgress(player, questKey);
    }

    @Override
    public void completeQuest(UUID player, String questKey) {
        if (!campaignService.getPlayableQuestNames(player).contains(questKey)) {
            return;
        }

        QuestStatus current = statusService.getQuestStatus(player, questKey);

        if (current == null) {
            return;
        }

        if (current != QuestStatus.READY) {
            return;
        }

        statusService.updateStatus(player, questKey, QuestStatus.COMPLETED);

        eventPublisher.publish(
                new QuestCompletedEvent(
                        player, questService.getQuest(questKey)
        ));

        unlockQuests(player);
    }

    @Override
    public void unlockQuests(UUID player) {
        unlockQuests(player, campaignService.getPlayableQuestNames(player));
    }

    @Override
    public void unlockQuests(UUID player, Collection<String> questKeys) {

        Set<String> completed = statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);
        List<SkillSnapshot> skills = skillService.getSkills(player).stream()
                .map(Skill::snapshot)
                .toList();

        RequirementContext context = new RequirementContext(
                completed,
                skills,
                Optional.empty()
        );

        Set<String> lockedQuests = statusService.getQuestsWithStatus(player, QuestStatus.LOCKED);

        questKeys.stream()
                .distinct()
                .filter(lockedQuests::contains)
                .filter(questKey -> {
                    Quest quest = questService.getQuest(questKey);
                    return quest != null && quest.getMethod() != Availability.DIALOGUE;
                })
                .filter(q ->
                        requirementEvaluator.areMet(questService.getRequirements(q), context)
                )
                .forEach(q -> {
                    statusService.updateStatus(
                            player,
                            q,
                            QuestStatus.UNLOCKED
                    );
                    eventPublisher.publish(
                            new QuestUnlockedEvent(player, q)
                    );
                });
    }

    @Override
    public void unlockQuest(UUID player, String questKey) {
        QuestStatus current = statusService.getQuestStatus(player, questKey);

        if (current == null) {
            return;
        }

        if (current != QuestStatus.LOCKED) {
            return;
        }

        statusService.updateStatus(player, questKey, QuestStatus.UNLOCKED);
        eventPublisher.publish(
                new QuestUnlockedEvent(
                        player, questKey
                )
        );
    }

    @Override
    public void unlockQuestFromNpc(UUID player, String questKey, String npcId) {
        QuestStatus current = statusService.getQuestStatus(player, questKey);

        if (current == null) {
            return;
        }

        if (current == QuestStatus.READY) {
            completeQuest(player, questKey);
            return; // complete quest and don't do anything else.
        }

        if (current == QuestStatus.UNLOCKED) {
            activateQuest(player, questKey);
            return; // already unlocked, accept
        }

        if (current != QuestStatus.LOCKED) {
            return; // its active, ready or completed -> do nothing
        }

        Set<String> completed =
                statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);

        List<SkillSnapshot> skills = skillService.getSkills(player).stream()
                .map(Skill::snapshot)
                .toList();

        RequirementContext context = new RequirementContext(
                completed,
                skills,
                Optional.of(npcId)
        );

        Quest quest = questService.getQuest(questKey);

        if (quest == null) {
            return; // status exists, but the definition is no longer loaded
        }

        boolean met = requirementEvaluator.areMet(quest.getRequirements(), context);

        if (!met) {
            return;
        }

        statusService.updateStatus(player, questKey, QuestStatus.UNLOCKED);
        eventPublisher.publish(
                new QuestUnlockedEvent(
                        player, questKey
                )
        );
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
