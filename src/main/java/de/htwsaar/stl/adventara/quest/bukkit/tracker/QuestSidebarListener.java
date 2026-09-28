package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class QuestSidebarListener {

    private final EventBus eventBus;
    private final QuestTrackerService trackerService;
    private final QuestService questService;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    /*
    Remove Player from tracker when he leaves.
     */
    @Subscribe
    public void onPlayerLeftEvent(PlayerLeftEvent event) {
        trackerService.removePlayer(event.getPlayer());
    }

    /*
    Update Progress on Scoreboard when Progress increases.
     */
    @Subscribe
    public void onProgressUpdatedEvent(ProgressUpdatedEvent event) {
        Quest quest = questService.getQuest(event.getQuestKey());

        trackerService.update(event.getPlayer(), quest);
    }

    /*
    Remove Quest from Scoreboard when it's Ready.
     */
    @Subscribe
    public void onQuestReadyEvent(QuestReadyEvent event) {
        Quest quest = questService.getQuest(event.getQuestKey());

        trackerService.removeQuest(event.getPlayer(), quest);
    }
}