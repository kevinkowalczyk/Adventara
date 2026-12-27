package io.github.kevinkowalczyk.adventara.quest.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.CraftableItemCatalog;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.Iterator;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ComplexRecipe;
import org.bukkit.inventory.CraftingRecipe;
import org.bukkit.inventory.ItemType;
import org.bukkit.inventory.Recipe;
import org.springframework.stereotype.Component;

/** Checks Bukkit's loaded recipes for crafting recipes that produce a given item. */
@Component
public class BukkitCraftableItemCatalog implements CraftableItemCatalog {

    @Override
    public boolean isCraftable(ItemKey item) {
        Objects.requireNonNull(item, "item");
        NamespacedKey key = NamespacedKey.fromString(item.namespacedKey());
        if (key == null) {
            return false;
        }
        ItemType type = RegistryAccess.registryAccess().getRegistry(RegistryKey.ITEM).get(key);
        if (type == null || type == ItemType.AIR) {
            return false;
        }
        boolean hasDirectRecipe = Bukkit.getRecipesFor(type.createItemStack()).stream()
                .anyMatch(recipe -> recipe instanceof CraftingRecipe || recipe instanceof ComplexRecipe);
        if (hasDirectRecipe) {
            return true;
        }
        return hasEmptyComplexRecipe(key);
    }

    /**
     * Complex recipes with dynamic outputs (such as {@code minecraft:firework_rocket}) expose an empty
     * result stack and are omitted by {@link Bukkit#getRecipesFor}, so match them by recipe key.
     */
    private static boolean hasEmptyComplexRecipe(NamespacedKey itemKey) {
        Iterator<Recipe> recipes = Bukkit.recipeIterator();
        while (recipes.hasNext()) {
            Recipe recipe = recipes.next();
            if (recipe instanceof ComplexRecipe complex
                    && complex.getResult().isEmpty()
                    && itemKey.equals(complex.getKey())) {
                return true;
            }
        }
        return false;
    }
}
