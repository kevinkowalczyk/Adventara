package io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreSegment;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.skills.application.model.AbilityUpgradeView;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Duration;
import java.util.Locale;

/** English menu copy, shared by cards, renderers and action feedback. */
public final class SkillMenuTexts {
    public static final String TITLE = "Skills";
    public static final String OPEN_DETAIL = "Abilities & level road";
    public static final String ALL_SKILLS = "All skills";
    public static final String BEST_SOURCES = "Best sources";
    public static final String NO_ABILITIES = "No abilities configured";
    public static final String NO_ABILITIES_DETAIL = "Gain levels through the sources listed in Skills.";
    public static final String MAX_ABILITY = "Max level reached";
    public static final String LOCKED = "Locked";
    public static final String READY = "Ready";
    public static final String COOLDOWN = "Cooldown";
    public static final String ACTIVE = "Active";
    public static final String ACTIVATE = "Activate ability";
    public static final String ACTIVATED = "Ability activated!";
    public static final String CANNOT_ACTIVATE = "This ability cannot be activated.";
    public static final String NOT_UNLOCKED = "This ability is not unlocked at your level.";
    public static final String TOTAL_LEVEL = "Total level ";

    private SkillMenuTexts() { }

    public static String name(Enum<?> type) {
        return GuiTextFormat.formatEnumName(type.name());
    }

    public static String value(AbilityType type, AbilityValue value) {
        return value == null ? LOCKED : type.getValueFormat().format(value.value());
    }

    public static String upgrade(AbilityUpgradeView upgrade) {
        return name(upgrade.abilityType()) + ": " + value(upgrade.abilityType(), upgrade.before())
                + " → " + value(upgrade.abilityType(), upgrade.after());
    }

    public static String moreUpgrades(int count) {
        return "+" + count + " more upgrades";
    }

    /** @param experienceUnits fixed-point experience, shown rounded to one decimal */
    public static String source(String name, long experienceUnits) {
        String xp = new BigDecimal(Experience.format(experienceUnits))
                .setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        return name + " · " + xp + " XP";
    }

    public static String level(int level) {
        return "Level " + level;
    }

    public static String next(int level, String change) {
        return "Next at Lv " + level + ": " + change;
    }

    public static String command(AbilityType ability) {
        return "Activate with /ability activate " + ability.name().toLowerCase(Locale.ROOT);
    }

    public static String cooldown(Duration duration) {
        long seconds = duration.toSeconds() + (duration.toNanosPart() > 0 ? 1 : 0);
        return "Cooldown: " + seconds + "s remaining";
    }

    public static Lore experience(SkillProgress progress) {
        long required = Math.max(0, progress.experienceToNextLevel());
        long current = Math.clamp(progress.experience(), 0, required);
        int percent = required == 0 ? 100 : (int) (current * 100.0 / required);
        var bar = LoreBuilder.progressLine(percent, 100);
        return new LoreBuilder().line(bar.segments().get(0), bar.segments().get(1),
                        LoreSegment.of(" " + percent + "%", MenuColor.TEXT))
                .text(xp(current) + " / " + xp(required) + " XP").build();
    }

    private static String xp(long units) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
        format.setMaximumFractionDigits(2);
        return format.format(BigDecimal.valueOf(units, 2));
    }
}
