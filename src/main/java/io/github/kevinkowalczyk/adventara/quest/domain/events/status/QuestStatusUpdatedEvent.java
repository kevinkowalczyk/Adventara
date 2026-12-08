package io.github.kevinkowalczyk.adventara.quest.domain.events.status;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class QuestStatusUpdatedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final QuestId questId;
    private final QuestStatus newStatus;

    @Override
    public String debugDescription() {
        return "quest=%s, status=%s"
                .formatted(questId, newStatus);
    }
}
