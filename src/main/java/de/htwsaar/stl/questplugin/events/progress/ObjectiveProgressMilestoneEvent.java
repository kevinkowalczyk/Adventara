package de.htwsaar.stl.questplugin.events.progress;

import de.htwsaar.stl.questplugin.debug.DebuggableEvent;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class ObjectiveProgressMilestoneEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final String questName;
    private final String objectiveTitle;
    private final int currentProgress;
    private final int requiredProgress;

    private final QuestProgressMileStone questProgressMileStone;

    @Override
    public String debugDescription() {
        return "quest=%s, objective=%s, progress=%d/%d, milestone=%s"
                .formatted(questName, objectiveTitle, currentProgress, requiredProgress, questProgressMileStone);
    }
}
