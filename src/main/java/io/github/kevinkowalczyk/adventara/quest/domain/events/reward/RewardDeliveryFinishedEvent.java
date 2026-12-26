package io.github.kevinkowalczyk.adventara.quest.domain.events.reward;

import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.UUID;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Fired after an attempt to deliver the outstanding rewards of a completed quest, at completion or at a
 * later login. It may be published outside the player's context, so subscribers must dispatch player work.
 */
@Getter
@RequiredArgsConstructor
public class RewardDeliveryFinishedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final QuestId questId;
    /** Whether no reward of the quest is outstanding any more. */
    private final boolean complete;

    @Override
    public String debugDescription() {
        return "quest=%s complete=%s".formatted(questId, complete);
    }
}
