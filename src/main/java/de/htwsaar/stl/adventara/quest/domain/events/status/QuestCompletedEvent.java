package de.htwsaar.stl.adventara.quest.domain.events.status;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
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
    private final String questKey;

    @Override
    public String debugDescription() {
        return "quest=%s"
                .formatted(questKey);
    }
}
