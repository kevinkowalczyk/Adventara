package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementDisplayStatus;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementPrerequisite;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.AchievementStatusFilter;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** English achievement copy; dates use an explicit server zone and English month names. */
public final class AchievementMenuTexts {
    public static final String TITLE = "Achievements";
    public static final String ALL = "All";
    public static final String LOADING = "Loading achievements…";
    public static final String FAILED = "Achievements could not be loaded";
    public static final String UNAVAILABLE = "Achievements are unavailable";
    public static final String EMPTY = "No matching achievements";
    public static final String NO_ACHIEVEMENTS = "This server has no achievements yet";
    public static final String PREREQUISITES = "Prerequisites";
    public static final String NEXT_STATUS = "Next status";
    public static final String PREVIOUS_STATUS = "Previous status";
    public static final String PREVIOUS_CATEGORIES = "◀ Previous categories";
    public static final String NEXT_CATEGORIES = "Next categories ▶";
    public static final String SHOW_CATEGORY = "Show category";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH);

    private AchievementMenuTexts() { }

    public static String rank(Enum<?> rank) {
        return GuiTextFormat.formatEnumName(rank.name());
    }

    public static String date(Instant instant, ZoneId zone) {
        return "Unlocked: " + DATE.withZone(zone).format(instant);
    }

    public static String summary(long unlocked, int total) {
        return "Unlocked " + unlocked + " / " + total;
    }

    public static String status(AchievementDisplayStatus status) {
        return switch (status) {
            case UNLOCKED -> "✔ Unlocked";
            case BLOCKED -> "◇ Complete prerequisites first";
            case LOCKED -> "➜ In progress";
        };
    }

    public static String prerequisite(AchievementPrerequisite prerequisite) {
        return (prerequisite.met() ? "✔ " : "✖ ") + prerequisite.title();
    }

    public static String filter(AchievementStatusFilter status) {
        return switch (status) {
            case ALL -> ALL;
            case LOCKED -> "In progress";
            case BLOCKED -> "Blocked";
            case UNLOCKED -> "Unlocked";
        };
    }

    public static String filterTitle(AchievementStatusFilter status) {
        return "Status: " + filter(status);
    }
}
