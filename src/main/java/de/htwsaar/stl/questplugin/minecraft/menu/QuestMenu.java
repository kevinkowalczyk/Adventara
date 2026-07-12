package de.htwsaar.stl.questplugin.minecraft.menu;

import com.google.common.eventbus.EventBus;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor
public class QuestMenu implements InventoryHolder {

    private final Player player;
    private final EventBus eventBus;
    private Inventory inventory;

    @PostConstruct
    public void init() {
        this.inventory = Bukkit.createInventory(this, 27, Component.text("AdminTools Menu"));
        player.sendRichMessage("QuestMenu has been created");
        showInventory();
    }

    private void showInventory() {
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
