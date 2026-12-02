package io.github.kevinkowalczyk.adventara.quest.domain.lifecycle;

import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Objects;
import java.util.Optional;

/**
 * Lifecycle rules of a quest status: {@code LOCKED -> UNLOCKED -> ACTIVE -> READY -> COMPLETED}.
 * Every step moves exactly one status forward; there are no backward transitions.
 * Pure and thread-safe; callers decide whether the preconditions of a step (requirements,
 * campaign scope, finished objectives) are met.
 */
public final class QuestTransitions {

    private QuestTransitions() {
    }

    /** @return the status following {@code current}, or empty for {@code COMPLETED} */
    public static Optional<QuestStatus> next(QuestStatus current) {
        return switch (Objects.requireNonNull(current, "current")) {
            case LOCKED -> Optional.of(QuestStatus.UNLOCKED);
            case UNLOCKED -> Optional.of(QuestStatus.ACTIVE);
            case ACTIVE -> Optional.of(QuestStatus.READY);
            case READY -> Optional.of(QuestStatus.COMPLETED);
            case COMPLETED -> Optional.empty();
        };
    }

    /** @return whether {@code to} directly follows {@code from} */
    public static boolean isAllowed(QuestStatus from, QuestStatus to) {
        return next(from).filter(to::equals).isPresent();
    }

    /**
     * Target of a player interaction with a quest (journal click or NPC turn-in). Players can only
     * accept unlocked quests and hand in ready quests; other statuses ignore the interaction.
     *
     * @return {@code ACTIVE} for unlocked, {@code COMPLETED} for ready quests, otherwise empty
     */
    public static Optional<QuestStatus> interactionTarget(QuestStatus current) {
        return switch (Objects.requireNonNull(current, "current")) {
            case UNLOCKED, READY -> next(current);
            case LOCKED, ACTIVE, COMPLETED -> Optional.empty();
        };
    }

    /**
     * Outcome of accepting a quest through dialogue. Dialogue acceptance may skip the requirement
     * check of a locked quest, so locked and unlocked quests are both started.
     */
    public static AcceptanceResult acceptance(QuestStatus current) {
        return switch (Objects.requireNonNull(current, "current")) {
            case LOCKED, UNLOCKED -> AcceptanceResult.ACCEPTED;
            case ACTIVE -> AcceptanceResult.ALREADY_ACTIVE;
            case READY -> AcceptanceResult.ALREADY_READY;
            case COMPLETED -> AcceptanceResult.ALREADY_COMPLETED;
        };
    }
}
