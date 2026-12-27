package io.github.kevinkowalczyk.adventara.quest.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.CraftableItemCatalog;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.CraftingRecipe;
import org.bukkit.inventory.ItemType;
import org.springframework.stereotype.Component;

/** Checks Bukkit's loaded recipes for crafting recipes that produce a given item. */
@Component
public class BukkitCraftableItemCatalog implements CraftableItemCatalog {

    @Override
    public boolean isCraftable(ItemKey item) {
        Objects.requireNonNull(item, "item");
        return itemType(item)
                .map(type -> Bukkit.getRecipesFor(type.createItemStack()).stream()
                        .anyMatch(CraftingRecipe.class::isInstance))
                .orElse(false);
    }

    private static Optional<ItemType> itemType(ItemKey item) {
        return Optional.ofNullable(NamespacedKey.fromString(item.namespacedKey()))
                .map(RegistryAccess.registryAccess().getRegistry(RegistryKey.ITEM)::get)
                .filter(type -> type != ItemType.AIR);
    }
}
