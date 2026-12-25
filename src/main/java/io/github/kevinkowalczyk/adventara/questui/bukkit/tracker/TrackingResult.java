package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

/** The outcome of toggling a quest on the sidebar. */
public enum TrackingResult {
    /** The quest is now shown on the sidebar. */
    PINNED,
    /** The quest was removed from the sidebar. */
    UNPINNED,
    /** Only active or ready quests can be tracked. */
    NOT_ACTIVE,
    /** The sidebar has no room for the quest's lines. */
    NO_ROOM,
    /** The quest is already shown automatically with the tracked story. */
    SHOWN_BY_STORY,
    /** The quest has no definition (anymore). */
    UNKNOWN_QUEST
}
