package de.htwsaar.stl.adventara.achievement.bukkit;

import de.htwsaar.stl.adventara.achievement.infrastructure.menu.AchievementPageState;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/** One holder and inventory per opening; accessed only in its player's execution context. */
public final class AchievementMenu implements InventoryHolder {
    private final UUID player;
    private final Inventory inventory;
    private final AchievementPageState pageState = new AchievementPageState();
    private int pageCount = 1;
    public AchievementPageState pageState() { return pageState; }
    public int pageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }

    public AchievementMenu(UUID player) {
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, Component.text("Achievements"));
    }

    public UUID player() { return player; }
    @Override public @NotNull Inventory getInventory() { return inventory; }
}
