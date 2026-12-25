package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.StatusStyle;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;

/** All player-facing texts of the quest menus in one place, ready to move into a message file. */
public final class QuestMenuTexts {
    public static final String OPEN_STORY = "Open story";
    public static final String SHOW_WAY = "Show the way";

    public static final String JOURNAL_TITLE = "Quest Journal";
    public static final String SIDE_QUEST = "Side quest";
    public static final String TRACKED = "◆ Tracked on sidebar";
    public static final String SHOWN_BY_STORY = "◆ On sidebar with your story";
    public static final String MORE_OBJECTIVES = "+%d more";
    public static final String DESCRIPTION = "Story";
    public static final String OBJECTIVES = "Objectives";
    public static final String REWARDS = "Rewards";
    public static final String REQUIREMENTS = "Requirements";
    public static final String NO_REQUIREMENTS = "No requirements";
    public static final String NO_QUESTS = "Nothing here yet";
    public static final String NO_QUESTS_HINT = "Try another tab or scope.";
    public static final String CAMPAIGN_LINK = "Part of the story";
    public static final String NOT_IN_CAMPAIGN = "This quest is not part of a campaign.";
    public static final String SCOPE = "Show: ";
    public static final String NEXT_SCOPE = "Next";
    public static final String PREVIOUS_SCOPE = "Previous";
    public static final String GUIDANCE = "★ Next steps";
    public static final String GUIDANCE_OPEN = "Show all steps";
    public static final String TALK_TO = "Talk to ";
    public static final String CARRY = "You carry %d / %d %s";
    public static final String ACCEPTED = "%s accepted.";
    public static final String CLAIMED = "Rewards of %s claimed.";
    public static final String CLAIMED_PARTLY = "%s completed, but not every reward could be delivered.";
    public static final String NOT_ACCEPTED = "%s cannot be accepted right now.";
    public static final String NOT_CLAIMED = "%s cannot be completed right now.";
    public static final String LOCKED_REASON = "Complete the requirements first.";
    public static final String NPC_MENU_TITLE = "%s · Quests";

    private QuestMenuTexts() {
    }

    public static StatusStyle style(QuestStatus status) {
        return switch (status) {
            case READY -> StatusStyle.READY;
            case ACTIVE -> StatusStyle.ACTIVE;
            case UNLOCKED -> StatusStyle.AVAILABLE;
            case LOCKED -> StatusStyle.LOCKED;
            case COMPLETED -> StatusStyle.DONE;
        };
    }

    public static String statusLabel(QuestStatus status) {
        return switch (status) {
            case READY -> "Ready to claim";
            case ACTIVE -> "In progress";
            case UNLOCKED -> "Available";
            case LOCKED -> "Locked";
            case COMPLETED -> "Completed";
        };
    }

    public static String typeLabel(QuestType type) {
        if (type == null) {
            return "Quest";
        }
        return switch (type) {
            case FARMING -> "Gathering";
            case FIGHTING -> "Combat";
            case EXPLORATION -> "Exploration";
        };
    }

    /** "minecraft:oak_log" → "Oak Log"; keys without namespace are formatted as well. */
    public static String keyLabel(String key) {
        String path = key.contains(":") ? key.substring(key.indexOf(':') + 1) : key;
        return GuiTextFormat.formatEnumName(path);
    }

    /** Shortens {@code title} with an ellipsis so that it fits together with {@code suffix}. */
    public static String fit(String title, String suffix, int width) {
        int room = width - suffix.length();
        if (title.length() <= room) {
            return title;
        }
        return room <= 1 ? "…" : title.substring(0, room - 1).stripTrailing() + "…";
    }

    /** @return the card line saying why the quest is on the sidebar, if it is */
    public static Optional<String> sidebarLine(SidebarPresence sidebar) {
        return switch (sidebar) {
            case HIDDEN -> Optional.empty();
            case PINNED -> Optional.of(TRACKED);
            case STORY -> Optional.of(SHOWN_BY_STORY);
        };
    }
}
