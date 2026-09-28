package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class QuestTrackerService {

    private final Map<UUID, PlayerQuestTracker> trackers = new ConcurrentHashMap<>();
    private final QuestProgressCache progressCache;
    private final QuestStatusCache questStatusCache;
    private final QuestService questService;

    public void removePlayer(UUID player) {
        trackers.remove(player);
    }

    public void toggle(UUID player, String questKey) {
        Quest quest = questService.getQuest(questKey);

        if (quest == null) {
            return;
        }

        if (isTracked(player, quest)) {
            removeQuest(player, quest);
        } else {
            // Only Quests that are ACTIVE can be pinned to the scoreboard.
            questStatusCache.get(player, quest.getId()).ifPresent(status -> {
                if (status == QuestStatus.ACTIVE) {
                    trackQuest(player, quest);
                }
            });
        }
    }

    private boolean isTracked(UUID player, Quest quest) {
        PlayerQuestTracker tracker = trackers.get(player);

        if (tracker == null) {
            return false;
        }

        return tracker.contains(quest.getId());
    }

    public void removeQuest(UUID player, Quest quest) {
        PlayerQuestTracker tracker = trackers.get(player);

        if (tracker == null) {
            return;
        }

        tracker.removeQuest(quest.getId());
    }

    private void trackQuest(UUID player, Quest quest) {
        PlayerQuestTracker tracker = trackers.computeIfAbsent(player,
                k -> new PlayerQuestTracker(player, progressCache));

        tracker.track(quest);
    }

    public void update(UUID player, Quest quest) {
        PlayerQuestTracker tracker = trackers.get(player);

        if (tracker != null) {
            tracker.update(quest);
        }
    }
}