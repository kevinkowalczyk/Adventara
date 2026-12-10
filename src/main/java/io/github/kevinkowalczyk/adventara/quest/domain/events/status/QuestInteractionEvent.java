package io.github.kevinkowalczyk.adventara.quest.domain.events.status;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player interacts with a quest (e.g. clicking it in the menu)
 */
@Getter
@RequiredArgsConstructor
public class QuestInteractionEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final QuestId questId;

    @Override
    public String debugDescription() {
        return "quest=%s"
                .formatted(questId);
    }
}
