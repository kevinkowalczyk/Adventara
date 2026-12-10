package io.github.kevinkowalczyk.adventara.quest.domain.events.status;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Fired when a player completes a quest. Subscribers resolve the definition, e.g. its rewards,
 * through {@code QuestCatalogQuery}.
 */
@Getter
@RequiredArgsConstructor
public class QuestCompletedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final QuestId questId;

    @Override
    public String debugDescription() {
        return "quest=%s"
                .formatted(questId);
    }
}
