package de.htwsaar.stl.adventara.achievement.bukkit.menu.card;

import java.util.Locale;

/** Vanilla item keys selected by category; custom categories have a paper fallback. */
public final class AchievementIcons {
    private AchievementIcons() { }

    public static String forCategory(String category) {
        return switch (category.strip().toLowerCase(Locale.ROOT)) {
            case "quests" -> "minecraft:book";
            case "campaigns" -> "minecraft:filled_map";
            case "skills" -> "minecraft:diamond_pickaxe";
            case "exploration" -> "minecraft:compass";
            case "gathering" -> "minecraft:iron_axe";
            case "combat" -> "minecraft:diamond_sword";
            default -> "minecraft:paper";
        };
    }
}
