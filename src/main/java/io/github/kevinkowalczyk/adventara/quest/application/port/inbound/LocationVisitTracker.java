package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.UUID;

/**
 * Tracks players with open {@code VISIT_LOCATION} objectives so arrival checks run only when
 * needed, without scanning the quest catalogue on every movement.
 */
public interface LocationVisitTracker {

    /** @return whether the player currently has at least one open {@code VISIT_LOCATION} objective */
    boolean hasOpenObjectives(UUID player);

    /** Evaluates an arrival position when the player has an open {@code VISIT_LOCATION} objective. */
    void recordArrival(UUID player, WorldPosition position);

    /** Loads open {@code VISIT_LOCATION} quests for a newly loaded player and checks their current position. */
    void onPlayerLoaded(UUID player);

    /** Drops cached tracking state when a player leaves. */
    void onPlayerLeft(UUID player);

    /** Updates tracked visit quests after a status transition. */
    void onQuestStatusUpdated(UUID player, QuestId questId, QuestStatus status);

    /** Checks the player's current position after a quest is activated. */
    void onQuestActivated(UUID player, QuestId questId);

    /** Refreshes whether a tracked quest still has open {@code VISIT_LOCATION} objectives. */
    void onProgressUpdated(UUID player, QuestId questId);
}
