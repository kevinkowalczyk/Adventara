package io.github.kevinkowalczyk.adventara.quest.domain.events.progress;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class ObjectiveProgressMilestoneEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final QuestId questId;
    private final ObjectiveKey objectiveKey;
    private final int currentProgress;
    private final int requiredProgress;

    private final QuestProgressMileStone questProgressMileStone;

    @Override
    public String debugDescription() {
        return "quest=%s, objective=%s, progress=%d/%d, milestone=%s"
                .formatted(questId, objectiveKey, currentProgress, requiredProgress, questProgressMileStone);
    }
}
