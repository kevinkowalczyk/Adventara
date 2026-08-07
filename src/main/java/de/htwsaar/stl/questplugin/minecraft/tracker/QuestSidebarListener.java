package de.htwsaar.stl.questplugin.minecraft.tracker;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerLeftEvent;
import de.htwsaar.stl.questplugin.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.questplugin.events.status.QuestReadyEvent;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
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
        Quest quest = questService.getQuest(event.getQuestName());

        trackerService.update(event.getPlayer(), quest);
    }

    /*
    Remove Quest from Scoreboard when it's Ready.
     */
    @Subscribe
    public void onQuestReadyEvent(QuestReadyEvent event) {
        Quest quest = questService.getQuest(event.getQuestName());

        trackerService.removeQuest(event.getPlayer(), quest);
    }
}