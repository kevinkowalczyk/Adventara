package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import org.bukkit.entity.Player;

/** Answers a tracking toggle on the action bar, so it never fails silently. */
public final class TrackingFeedback {

    private TrackingFeedback() {
    }

    /** @return the player-facing text for the outcome */
    public static String message(TrackingResult result, String questName) {
        return switch (result) {
            case PINNED -> questName + " is now tracked.";
            case UNPINNED -> questName + " is no longer tracked.";
            case NOT_ACTIVE -> "Only active or ready quests can be tracked.";
            case NO_ROOM -> MenuFeedback.SIDEBAR_FULL;
            case SHOWN_BY_STORY -> questName + " is already on your sidebar with your story.";
            case UNKNOWN_QUEST -> "This quest is no longer available.";
        };
    }

    /** Must be called in the player's context. */
    public static void show(MenuFeedback feedback, Player player, TrackingResult result, String questName) {
        String message = message(result, questName);
        switch (result) {
            case PINNED -> feedback.success(player, message);
            case UNPINNED, SHOWN_BY_STORY -> feedback.info(player, message);
            default -> feedback.error(player, message);
        }
    }
}
