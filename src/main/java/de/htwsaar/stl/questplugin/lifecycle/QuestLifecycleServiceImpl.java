package de.htwsaar.stl.questplugin.lifecycle;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.questplugin.events.status.*;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class QuestLifecycleServiceImpl implements QuestLifecycleService {

    private final SkillProgressionService skillService;
    private final QuestStatusService statusService;
    private final QuestProgressService progressService;
    private final QuestService questService;
    private final CampaignService campaignService;
    private final EventBus eventBus;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @PreDestroy
    private void destroy() {
        eventBus.unregister(this);
    }

    @Subscribe
    private void onQuestReadyEvent(QuestReadyEvent event) {
        readyQuest(event.getPlayer(), event.getQuestName());
    }

    @Subscribe
    private void onQuestInteraction(QuestInteractionEvent event) {
        UUID player = event.getPlayer();
        String questName = event.getQuestName();

        QuestStatus questStatus = statusService.getQuestStatus(player, questName);

        switch (questStatus) {
            case UNLOCKED -> activateQuest(player, questName);
            case READY -> completeQuest(player, questName);
            default -> { /* do nothing */}
        }
    }

    @Subscribe
    private void onNpcInteraction(NpcInteractionEvent event) {
        unlockQuestFromNpc(
                event.getPlayer(),
                event.getQuestName(),
                event.getNpcId()
        );
    }

    @Override
    public void activateQuest(UUID player, String questName) {

        QuestStatus current = statusService.getQuestStatus(player, questName);

        if (current != QuestStatus.UNLOCKED) {
            return;
        }

        statusService.updateStatus(player,
                questName,
                QuestStatus.ACTIVE
        );

        progressService.createProgress(player,
                questName
        );

        eventBus.post(new QuestActivatedEvent(player, questName));
    }

    @Override
    public void readyQuest(UUID player, String questName) {
        QuestStatus current = statusService.getQuestStatus(player, questName);

        if (current != QuestStatus.ACTIVE) {
            return;
        }

        statusService.updateStatus(player, questName, QuestStatus.READY);
        progressService.deleteProgress(player, questName);
    }

    @Override
    public void completeQuest(UUID player, String questName) {
        if (!campaignService.getPlayableQuestNames(player).contains(questName)) {
            return;
        }

        QuestStatus current = statusService.getQuestStatus(player, questName);

        if (current != QuestStatus.READY) {
            return;
        }

        statusService.updateStatus(player, questName, QuestStatus.COMPLETED);

        eventBus.post(new QuestCompletedEvent(
                player, questService.getQuest(questName)
        ));

        unlockQuests(player);
    }

    @Override
    public void unlockQuests(UUID player) {
        unlockQuests(player, campaignService.getPlayableQuestNames(player));
    }

    @Override
    public void unlockQuests(UUID player, Collection<String> questNames) {

        Set<String> completed = statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);
        List<Skill> skills = skillService.getSkills(player);

        RequirementContext context = new RequirementContext(
                completed,
                skills,
                Optional.empty()
        );

        Set<String> lockedQuests = statusService.getQuestsWithStatus(player, QuestStatus.LOCKED);

        questNames.stream()
                .distinct()
                .filter(lockedQuests::contains)
                .filter(q ->
                        questService.getRequirements(q)
                                .stream()
                                .allMatch(requirement -> requirement.isMet(context)
                                )
                )
                .forEach(q -> {
                    statusService.updateStatus(
                            player,
                            q,
                            QuestStatus.UNLOCKED
                    );

                    eventBus.post(new QuestUnlockedEvent(player, q));
                });
    }

    @Override
    public void unlockQuestFromNpc(UUID player, String questName, String npcId) {
        QuestStatus current = statusService.getQuestStatus(player, questName);

        if (current == QuestStatus.READY) {
            completeQuest(player, questName);
            return; // complete quest and don't do anything else.
        }

        if (current == QuestStatus.UNLOCKED) {
            activateQuest(player, questName);
            return; // already unlocked, accept
        }

        if (current != QuestStatus.LOCKED) {
            return; // its active, ready or completed -> do nothing
        }

        Set<String> completed =
                statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);

        List<Skill> skills = skillService.getSkills(player);

        RequirementContext context = new RequirementContext(
                completed,
                skills,
                Optional.of(npcId)
        );

        boolean met = questService.getQuest(questName)
                .getRequirements()
                .stream()
                .allMatch(requirement -> requirement.isMet(context));

        if (!met) {
            return;
        }

        statusService.updateStatus(player, questName, QuestStatus.UNLOCKED);
        eventBus.post(new QuestUnlockedEvent(
                player, questName)
        );
    }
}
