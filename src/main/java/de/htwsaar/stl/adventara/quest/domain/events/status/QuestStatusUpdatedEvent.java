package de.htwsaar.stl.adventara.quest.domain.events.status;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class QuestStatusUpdatedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final String questKey;
    private final QuestStatus newStatus;

    @Override
    public String debugDescription() {
        return "quest=%s, status=%s"
                .formatted(questKey, newStatus);
    }
}
