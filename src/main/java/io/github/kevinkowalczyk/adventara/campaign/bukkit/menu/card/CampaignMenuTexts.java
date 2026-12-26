package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.Optional;

/** Shared player-facing copy used by campaign cards and renderers. */
public final class CampaignMenuTexts {

    public static final String OVERVIEW_TITLE = "Campaigns";
    public static final String STORY_PROGRESS = "Story progress";
    public static final String STEPS_PAGE = "Steps %d / %d";
    public static final String UNKNOWN_STORY = "Story unavailable.";
    public static final String UNTRACKED_STORY = "Track this story to see its next steps.";
    public static final String CHOOSE_STORY = "Choose your story";
    public static final String NO_STORIES = "No stories here yet.";
    public static final String NO_CAMPAIGNS = "This server has no campaigns yet.";
    public static final String START = "Start";
    public static final String TRACK = "Track";
    public static final String UNTRACK = "Untrack";
    public static final String ON_SIDEBAR_PINNED = "◆ Tracked on sidebar";
    public static final String ON_SIDEBAR_STORY = "◆ On sidebar with your story";
    public static final String STARTED = "Story started";
    public static final String TRACKED = "Story tracked";
    public static final String UNTRACKED = "Story untracked";
    public static final String SIDEBAR_ON = "Guidance sidebar on";
    public static final String SIDEBAR_OFF = "Guidance sidebar off";
    public static final String NO_CONTACT_LOCATION = "This contact has no location yet.";
    public static final String NO_AREA_LOCATION = "This objective has no area to guide you to.";
    public static final String LOCKED_STORY = "This story is locked.";
    public static final String START_STORY_HINT = "Start this story";
    public static final String HIDE_STORY_HINT = "Stop showing this story";
    public static final String SHOW_STORY_HINT = "Show this story";
    public static final String OPEN_QUEST_DETAILS = "Open quest details";
    public static final String OPEN_QUEST = "Open quest";
    public static final String CHOOSE_STORY_HINT = "Choose a story";
    public static final String CLAIM_REWARDS_HINT = "Claim rewards";
    public static final String ACCEPT_HINT = "Accept";
    public static final String TRACK_OBJECTIVES_HINT = "Track objectives";
    public static final String WAYFIND_OBJECTIVE_HINT = "Wayfind to objective";
    public static final String WAYFIND_CONTACT_HINT = "Wayfind to contact";
    public static final String QUESTS_LABEL = "quests";
    public static final String OPEN_STORY_HINT = "Open story";
    public static final String GUIDANCE_SIDEBAR_ON = "Guidance sidebar: On";
    public static final String GUIDANCE_SIDEBAR_OFF = "Guidance sidebar: Off";
    public static final String HIDE_GUIDANCE_SIDEBAR = "Hide guidance and automatic tracking";
    public static final String SHOW_GUIDANCE_SIDEBAR = "Show guidance and automatic tracking";
    public static final String PATH_SEPARATOR = " · Path %d/%d";
    public static final String NEXT_PREFIX = "Next: ";
    public static final String TRACKED_MARKER = "★ ";
    public static final String HUB_NO_STORY_TITLE = "Choose your story";
    public static final String HUB_NO_STORY_TEXT = "Track a campaign to see your next step here.";
    public static final String GUIDANCE_LOADING = "Loading your next steps…";
    public static final String GUIDANCE_FAILED = "Guidance could not be loaded.";
    public static final String GUIDANCE_UNAVAILABLE = "Your story is not available right now.";
    public static final String CHOOSE_STORY_DETAILS = "Choose a story to see its path and next steps.";
    public static final String GUIDANCE_READY = "Your next steps are ready.";
    public static final String GUIDANCE_WAITING = "Waiting for the next step.";
    public static final String GUIDANCE_WAITING_DETAILS =
            "Complete current objectives or wait for a new contact.";
    public static final String START_TO_SEE_STEPS = "Start this story to see its next steps.";
    public static final String COMPLETED_STORY = "Story complete";
    public static final String COMPLETED_STORY_DETAILS = "This story's final goal has been reached.";
    public static final String IN_PROGRESS_SUMMARY = "In progress: ";
    public static final String NO_TRACKED_SUMMARY = "No story tracked yet.";

    private CampaignMenuTexts() {
    }

    public static String stepTitle(
            CampaignGuidanceAction action,
            String questName,
            String contactName
    ) {
        return switch (action) {
            case CLAIM_REWARD -> "Claim rewards of " + questName;
            case ACCEPT_FROM_JOURNAL -> "Accept " + questName;
            case TRACK_OBJECTIVES -> questName;
            case UNLOCK_AT_NPC, ACCEPT_AT_NPC ->
                    "Talk to " + contactName + " to accept " + questName;
            case ACCEPT_IN_DIALOGUE ->
                    "Talk to " + contactName + " to accept " + questName + " in dialogue";
        };
    }

    public static String statusLabel(CampaignStatus status) {
        return switch (status) {
            case IN_PROGRESS -> "In progress";
            case AVAILABLE -> "Available";
            case COMPLETED -> "Completed";
            case LOCKED -> "Locked";
        };
    }

    public static String progressLabel(int completed, int total) {
        int filled = total == 0 ? 0 : completed >= total ? 10 : completed * 10 / total;
        return "▰".repeat(filled) + "▱".repeat(10 - filled)
                + " " + completed + " / " + total + " " + QUESTS_LABEL;
    }

    public static String requirementLine(String name) {
        return "✖ Complete \"" + name + "\"";
    }

    public static String locationInWorld(String label, String world) {
        return label + " · in world " + world;
    }

    public static String locationBearing(String label, String arrow, long distance, String world) {
        return label + " · " + arrow + " " + distance + " m (" + world + ")";
    }

    public static String summary(long completed, long total, long inProgress) {
        return completed + " / " + total + " completed · " + inProgress + " in progress";
    }

    /** @return the line saying why a quest is on the sidebar, if it is */
    public static Optional<String> sidebarLine(SidebarPresence sidebar) {
        return switch (sidebar) {
            case HIDDEN -> Optional.empty();
            case PINNED -> Optional.of(ON_SIDEBAR_PINNED);
            case STORY -> Optional.of(ON_SIDEBAR_STORY);
        };
    }
}
