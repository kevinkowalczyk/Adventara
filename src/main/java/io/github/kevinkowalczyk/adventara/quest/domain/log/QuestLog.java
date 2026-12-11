package io.github.kevinkowalczyk.adventara.quest.domain.log;

import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The quest statuses of one player, with their lifecycle rules.
 *
 * <p>Lifecycle: {@code LOCKED -> UNLOCKED -> ACTIVE -> READY -> COMPLETED}, one step at a time, with
 * no backward moves. Each transition method returns {@code false} when the quest is unknown or not in
 * the expected status; then nothing changes and no event is recorded. A successful transition records
 * a {@link QuestStatusUpdatedEvent} followed by its specific event, if it has one, in pending order.
 * The caller pulls the pending events with {@link #pullEvents()} and publishes them.</p>
 *
 * <p>The log knows nothing about quest definitions, requirements, campaign scope or progress. The
 * application decides when a transition is wanted and what happens around it. Every method is
 * synchronized, so the log can be shared by the cache and the services.</p>
 */
public final class QuestLog {

    private final UUID player;
    private final Map<QuestId, QuestStatus> statuses;
    private final List<DomainEvent> pendingEvents = new ArrayList<>();

    private QuestLog(UUID player, Map<QuestId, QuestStatus> statuses) {
        this.player = Objects.requireNonNull(player, "player");
        this.statuses = new HashMap<>(statuses);
    }

    /** @return a log without any quest status */
    public static QuestLog empty(UUID player) {
        return new QuestLog(player, Map.of());
    }

    /** @return a log holding the statuses of the snapshot, without pending events */
    public static QuestLog restore(PlayerQuestStatuses snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        return new QuestLog(snapshot.player(), snapshot.statuses());
    }

    public UUID player() {
        return player;
    }

    /** @return the status of the quest, empty when the player has no status for it */
    public synchronized Optional<QuestStatus> statusOf(QuestId questId) {
        return Optional.ofNullable(statuses.get(Objects.requireNonNull(questId, "questId")));
    }

    /** @return the quests currently holding the given status */
    public synchronized Set<QuestId> questsWithStatus(QuestStatus status) {
        Objects.requireNonNull(status, "status");
        return statuses.entrySet().stream()
                .filter(entry -> entry.getValue() == status)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Target of a player interaction with a quest (journal click or NPC turn-in). Players can only
     * accept unlocked quests and hand in ready quests; other statuses ignore the interaction.
     *
     * @return {@code ACTIVE} for unlocked, {@code COMPLETED} for ready quests, otherwise empty
     */
    public synchronized Optional<QuestStatus> interactionTarget(QuestId questId) {
        return statusOf(questId).flatMap(status -> switch (status) {
            case UNLOCKED -> Optional.of(QuestStatus.ACTIVE);
            case READY -> Optional.of(QuestStatus.COMPLETED);
            case LOCKED, ACTIVE, COMPLETED -> Optional.empty();
        });
    }

    /**
     * Outcome of accepting a quest through dialogue. Dialogue acceptance may skip the requirement
     * check of a locked quest, so locked and unlocked quests are both accepted.
     */
    public synchronized AcceptanceResult acceptance(QuestId questId) {
        return statusOf(questId).map(status -> switch (status) {
            case LOCKED, UNLOCKED -> AcceptanceResult.ACCEPTED;
            case ACTIVE -> AcceptanceResult.ALREADY_ACTIVE;
            case READY -> AcceptanceResult.ALREADY_READY;
            case COMPLETED -> AcceptanceResult.ALREADY_COMPLETED;
        }).orElse(AcceptanceResult.QUEST_NOT_FOUND);
    }

    /** LOCKED -> UNLOCKED. */
    public synchronized boolean unlock(QuestId questId) {
        if (!move(questId, QuestStatus.LOCKED, QuestStatus.UNLOCKED)) {
            return false;
        }
        pendingEvents.add(new QuestUnlockedEvent(player, questId));
        return true;
    }

    /** UNLOCKED -> ACTIVE. */
    public synchronized boolean activate(QuestId questId) {
        if (!move(questId, QuestStatus.UNLOCKED, QuestStatus.ACTIVE)) {
            return false;
        }
        pendingEvents.add(new QuestActivatedEvent(player, questId));
        return true;
    }

    /** ACTIVE -> READY. Only the status update is recorded. */
    public synchronized boolean markReady(QuestId questId) {
        return move(questId, QuestStatus.ACTIVE, QuestStatus.READY);
    }

    /** READY -> COMPLETED. */
    public synchronized boolean complete(QuestId questId) {
        if (!move(questId, QuestStatus.READY, QuestStatus.COMPLETED)) {
            return false;
        }
        pendingEvents.add(new QuestCompletedEvent(player, questId));
        return true;
    }

    /**
     * Adds the quests the log has no status for, as {@code LOCKED}. Records no events, because
     * initialisation is not a lifecycle change.
     *
     * @return the quests that were added, in the order given
     */
    public synchronized List<QuestId> addMissing(Collection<QuestId> questIds) {
        List<QuestId> added = new ArrayList<>();
        for (QuestId questId : questIds) {
            Objects.requireNonNull(questId, "questId");
            if (!statuses.containsKey(questId)) {
                statuses.put(questId, QuestStatus.LOCKED);
                added.add(questId);
            }
        }
        return List.copyOf(added);
    }

    /**
     * Sets any status, bypassing the lifecycle rules. Used by administrators. Records only
     * {@link QuestStatusUpdatedEvent}, even when the status does not change.
     */
    public synchronized void overrideStatus(QuestId questId, QuestStatus status) {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(questId, "questId");
        statuses.put(questId, status);
        pendingEvents.add(new QuestStatusUpdatedEvent(player, questId, status));
    }

    /** @return the events recorded since the last call, in order, and clears them from the log */
    public synchronized List<DomainEvent> pullEvents() {
        List<DomainEvent> events = List.copyOf(pendingEvents);
        pendingEvents.clear();
        return events;
    }

    /** @return an immutable copy of all statuses of the player */
    public synchronized PlayerQuestStatuses snapshot() {
        return new PlayerQuestStatuses(player, statuses);
    }

    /** Moves one quest from {@code from} to {@code to} and records the status update. */
    private boolean move(QuestId questId, QuestStatus from, QuestStatus to) {
        Objects.requireNonNull(questId, "questId");
        if (statuses.get(questId) != from) {
            return false;
        }
        statuses.put(questId, to);
        pendingEvents.add(new QuestStatusUpdatedEvent(player, questId, to));
        return true;
    }
}
