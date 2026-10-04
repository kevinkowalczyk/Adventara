package de.htwsaar.stl.adventara.achievement.bukkit;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import java.util.UUID;

/** One holder and inventory per opening; accessed only in its player's execution context. */
public final class AchievementMenu implements InventoryHolder {
    private final UUID player;
    private final Inventory inventory;

    public AchievementMenu(UUID player) {
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 27, Component.text("Achievements"));
    }

    public UUID player() { return player; }
    @Override public @NotNull Inventory getInventory() { return inventory; }
}
