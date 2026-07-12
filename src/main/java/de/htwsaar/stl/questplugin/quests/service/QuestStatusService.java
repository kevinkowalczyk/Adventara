package de.htwsaar.stl.questplugin.quests.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusDao;
import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.events.*;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestStatusService {

    private final QuestStatusDao questStatusDao;
    private final QuestService questService;
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final EventBus eventBus;

    @PostConstruct
    private void postConstruct() {
        eventBus.register(this);
    }

    private void syncPlayerQuests(UUID player, Map<String, Quest> quests) {
         List<Quest> missingQuests = questStatusDao.getMissingQuestNames(player, quests.keySet())
                 .stream()
                 .map(quests::get)
                 .filter(Objects::nonNull)
                 .toList();

        questStatusDao.insertQuestStatuses(player, missingQuests);
        unlockQuests(player);
    }

    @Subscribe
    public void requestAllQuests(RequestAllQuestsEvent requestAllQuestsEvent) {
        Map<String, Quest> quests = questService.getAllQuests();
        UUID player = requestAllQuestsEvent.getPlayer();

        final Map<String, QuestStatus> questStatuses = new HashMap<>();
        quests.keySet().forEach(questName -> {
            questStatuses.put(questName, getQuestStatus(player, questName));
        });

        eventBus.post(new SendAllQuestsEvent(player, quests, questStatuses));
    }

    @Subscribe
    @SuppressWarnings("unused")
    public void changeQuestStatus(ChangeQuestStatusEvent changeQuestStatusEvent) {
        questStatusDao.setQuestStatus(changeQuestStatusEvent.getPlayer(), changeQuestStatusEvent.getQuestName(), changeQuestStatusEvent.getQuestStatus());
        // if the quest is now completed, unlock other quests that may have this quest as a requirement.
        if (changeQuestStatusEvent.getQuestStatus() == QuestStatus.COMPLETED) {
            unlockQuests(changeQuestStatusEvent.getPlayer());
        }
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void acceptQuest(AcceptQuestEvent acceptQuestEvent) {
        String quest =  acceptQuestEvent.getQuest();
        UUID player = acceptQuestEvent.getPlayer();
        QuestStatus status = getQuestStatus(player, quest);

        if (status == QuestStatus.UNLOCKED) {
            questStatusDao.setQuestStatus(player, quest, QuestStatus.ACTIVE);
        }
    }

    protected void readyQuest(UUID player, String quest) {
        QuestStatus status = getQuestStatus(player, quest);

        if (status == QuestStatus.ACTIVE) {
            questStatusDao.setQuestStatus(player, quest, QuestStatus.READY);
        }
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void completeQuest(AcceptQuestEvent acceptQuestEvent) {
        String quest =  acceptQuestEvent.getQuest();
        UUID player = acceptQuestEvent.getPlayer();
        QuestStatus status = getQuestStatus(player, quest);

        if (status == QuestStatus.READY) {
            questStatusDao.setQuestStatus(player, quest, QuestStatus.COMPLETED);
        }
    }

    @Subscribe
    @SuppressWarnings("unused")
    public void playerJoined(PlayerJoinedEvent playerJoinedEvent) {
        syncPlayerQuests(playerJoinedEvent.getUuid(), questService.getAllQuests());
    }

    public void empty() {
        questStatusDao.clearAllQuestStatuses();
    }

    public QuestStatus getQuestStatus(UUID player, String quest) {
        return questStatusDao.getQuestStatus(player, quest);
    }

    private void unlockQuests(UUID player) {
        final Set<String> completed = getQuestsWithStatus(player, QuestStatus.COMPLETED);
        final Set<String> locked = getQuestsWithStatus(player, QuestStatus.LOCKED);

        locked.stream()
                .filter(quest -> checkUnlockable(quest, completed))
                .forEach(quest -> questStatusDao.setQuestStatus(player, quest, QuestStatus.UNLOCKED));
    }

    private boolean checkUnlockable(String questName, Set<String> completed) {
        Collection<String> requirements = questService.getRequirements(questName);
        return completed.containsAll(requirements);
    }

    public Set<String> getQuestsWithStatus(UUID player, QuestStatus questStatus) {
        return questStatusDao.getQuestWithStatus(player, questStatus);
    }
}