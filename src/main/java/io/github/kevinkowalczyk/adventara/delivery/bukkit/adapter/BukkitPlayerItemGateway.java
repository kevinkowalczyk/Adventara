package io.github.kevinkowalczyk.adventara.delivery.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.delivery.domain.RemovalResult;
import io.github.kevinkowalczyk.adventara.delivery.application.port.outbound.PlayerItemGateway;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class BukkitPlayerItemGateway implements PlayerItemGateway {

    @Override
    public int count(UUID player, ItemKey item) {
        Player bukkitPlayer = Bukkit.getPlayer(player);
        Material material = resolveMaterial(item);

        if (bukkitPlayer == null || material == null) {
            return 0;
        }

        int amount = 0;
        for (ItemStack stack : bukkitPlayer.getInventory().getStorageContents()) {
            if (stack != null && stack.getType() == material) {
                amount += stack.getAmount();
            }
        }
        return amount;
    }

    @Override
    public RemovalResult remove(UUID player, ItemKey item, int amount) {
        Player bukkitPlayer = Bukkit.getPlayer(player);

        if (bukkitPlayer == null) {
            return RemovalResult.PLAYER_NOT_AVAILABLE;
        }

        Material material = resolveMaterial(item);
        if (material == null || amount <= 0 || count(player, item) < amount) {
            return RemovalResult.NOT_ENOUGH_ITEMS;
        }

        PlayerInventory inventory = bukkitPlayer.getInventory();
        int remaining = amount;

        for (int slot = 0; slot < inventory.getStorageContents().length && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType() != material) {
                continue;
            }

            int removed = Math.min(stack.getAmount(), remaining);
            int newAmount = stack.getAmount() - removed;

            if (newAmount == 0) {
                inventory.setItem(slot, null);
            } else {
                stack.setAmount(newAmount);
            }

            remaining -= removed;
        }

        return RemovalResult.REMOVED;
    }

    private Material resolveMaterial(ItemKey item) {
        NamespacedKey key = NamespacedKey.fromString(item.namespacedKey());
        return key == null ? null : Registry.MATERIAL.get(key);
    }
}
