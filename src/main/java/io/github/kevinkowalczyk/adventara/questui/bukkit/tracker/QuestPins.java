package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The quests one player pinned to the sidebar, in pin order and within its standalone line budget.
 * Not thread-safe; owned by the player's context.
 */
final class QuestPins {

    private final int maxLines;
    private final Map<QuestId, Quest> pinned = new LinkedHashMap<>();

    QuestPins(int maxLines) {
        this.maxLines = maxLines;
    }

    boolean isPinned(QuestId questId) {
        return pinned.containsKey(questId);
    }

    /**
     * Unpins a pinned quest, otherwise pins it if it is known, trackable, and fits by itself.
     * Story guidance does not reduce the pin budget; a previously admitted pin may be hidden while
     * the higher-priority story block is displayed and remains stored.
     *
     * @param definition the quest's current definition, if any
     * @param trackable whether the quest is currently active or ready
     */
    TrackingResult toggle(QuestId questId, Optional<Quest> definition, boolean trackable) {
        if (unpin(questId)) {
            return TrackingResult.UNPINNED;
        }
        if (definition.isEmpty()) {
            return TrackingResult.UNKNOWN_QUEST;
        }
        if (!trackable) {
            return TrackingResult.NOT_ACTIVE;
        }
        if (!hasRoomFor(definition.get())) {
            return TrackingResult.NO_ROOM;
        }
        pinned.put(questId, definition.get());
        return TrackingResult.PINNED;
    }

    /**
     * Pins stored quests again in their stored order; unknown, finished or oversized ones are
     * skipped, so the result is always a valid pin set.
     */
    void restore(List<QuestId> questIds, Function<QuestId, Optional<Quest>> definitions,
            Predicate<QuestId> trackable) {
        for (QuestId questId : questIds) {
            if (!isPinned(questId)) {
                toggle(questId, definitions.apply(questId), trackable.test(questId));
            }
        }
    }

    boolean unpin(QuestId questId) {
        return pinned.remove(questId) != null;
    }

    /** Replaces definitions by their current version and drops quests whose definition vanished. */
    void refreshDefinitions(Function<QuestId, Optional<Quest>> definitions) {
        pinned.replaceAll((questId, previous) -> definitions.apply(questId).orElse(null));
        pinned.values().removeIf(Objects::isNull);
    }

    boolean isEmpty() {
        return pinned.isEmpty();
    }

    List<Quest> quests() {
        return List.copyOf(pinned.values());
    }

    Set<QuestId> questIds() {
        return Set.copyOf(pinned.keySet());
    }

    /** @return the pinned quest ids in pin order */
    List<QuestId> orderedQuestIds() {
        return List.copyOf(pinned.keySet());
    }

    /** Each quest needs a heading plus one line per objective; admission reserves a divider. */
    private boolean hasRoomFor(Quest additional) {
        int lines = pinned.values().stream().mapToInt(QuestPins::linesFor).sum() + pinned.size();
        return lines + linesFor(additional) <= maxLines;
    }

    private static int linesFor(Quest quest) {
        return 1 + quest.objectives().size();
    }
}
