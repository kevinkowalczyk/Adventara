package io.github.kevinkowalczyk.adventara.achievement.application.model;

import java.util.Objects;

/**
 * One prerequisite of an achievement as the menu shows it.
 *
 * @param title display title, or the id when the definition is missing
 * @param met whether the player has unlocked it
 */
public record AchievementPrerequisite(String title, boolean met) {
    public AchievementPrerequisite {
        Objects.requireNonNull(title, "title");
    }
}
