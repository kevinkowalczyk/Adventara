package de.htwsaar.stl.adventara.quest.domain.events.progress;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class ObjectiveProgressMilestoneEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final String questKey;
    private final String objectiveKey;
    private final int currentProgress;
    private final int requiredProgress;

    private final QuestProgressMileStone questProgressMileStone;

    @Override
    public String debugDescription() {
        return "quest=%s, objective=%s, progress=%d/%d, milestone=%s"
                .formatted(questKey, objectiveKey, currentProgress, requiredProgress, questProgressMileStone);
    }
}
