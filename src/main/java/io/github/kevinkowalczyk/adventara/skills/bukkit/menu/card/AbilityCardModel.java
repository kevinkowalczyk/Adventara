package io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import java.time.Duration;
import java.util.NavigableMap;

/** Current and next configured value, with optional activation metadata. */
public record AbilityCardModel(AbilityType ability, String title, String iconKey,
        Lore lore, boolean activationAvailable, boolean active) {

    public static AbilityCardModel from(AbilityType ability, int level,
            NavigableMap<Integer, AbilityValue> levels, Duration cooldown,
            boolean activatable, boolean active) {
        var currentEntry = levels.floorEntry(level);
        AbilityValue current = currentEntry == null ? null : currentEntry.getValue();
        var next = levels.tailMap(level, false).entrySet().stream()
                .filter(entry -> !entry.getValue().equals(current)).findFirst();
        boolean unlocked = current != null && current.value() > 0;
        String label = activatable ? SkillMenuTexts.COOLDOWN : ability.getValueFormat().label();
        LoreBuilder lore = new LoreBuilder()
                .text(label + ": " + SkillMenuTexts.value(ability, current), MenuColor.TEXT);
        next.ifPresentOrElse(entry -> lore.text(SkillMenuTexts.next(entry.getKey(),
                        SkillMenuTexts.value(ability, current) + " → "
                                + SkillMenuTexts.value(ability, entry.getValue()))),
                () -> lore.text(SkillMenuTexts.MAX_ABILITY));
        if (activatable) {
            lore.blank();
            if (active) {
                lore.text(SkillMenuTexts.ACTIVE, MenuColor.ACTIVE);
            }
            lore.text(!unlocked ? SkillMenuTexts.LOCKED : cooldown.isZero()
                    ? SkillMenuTexts.READY : SkillMenuTexts.cooldown(cooldown));
            if (unlocked) {
                lore.text(SkillMenuTexts.command(ability));
            }
        }
        String icon = switch (ability.getValueFormat()) {
            case DURATION_SECONDS -> "minecraft:clock";
            case CHANCE_PERCENT -> "minecraft:nether_star";
            case MULTIPLIER -> "minecraft:experience_bottle";
            case FLAT_AMOUNT -> "minecraft:iron_ingot";
        };
        return new AbilityCardModel(ability, SkillMenuTexts.name(ability), icon, lore.build(),
                activatable && unlocked, active);
    }
}
