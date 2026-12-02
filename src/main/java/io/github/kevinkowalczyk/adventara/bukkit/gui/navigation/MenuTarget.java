package io.github.kevinkowalczyk.adventara.bukkit.gui.navigation;

import org.bukkit.Material;

/** The top-level menus reachable from the hub and the header tabs. */
public enum MenuTarget {
    HUB("Adventara", Material.NETHER_STAR),
    JOURNAL("Quest Journal", Material.WRITABLE_BOOK),
    CAMPAIGNS("Campaigns", Material.FILLED_MAP),
    SKILLS("Skills", Material.IRON_PICKAXE),
    ACHIEVEMENTS("Achievements", Material.GOLD_INGOT);

    private final String label;
    private final Material icon;

    MenuTarget(String label, Material icon) {
        this.label = label;
        this.icon = icon;
    }

    public String label() {
        return label;
    }

    public Material icon() {
        return icon;
    }
}
