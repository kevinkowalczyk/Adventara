package io.github.kevinkowalczyk.adventara.npc.bukkit;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class NpcKeys {
    private NpcKeys() {}

    public static NamespacedKey npcId(JavaPlugin plugin) {
        return new NamespacedKey(plugin, "npc-id");
    }
}
