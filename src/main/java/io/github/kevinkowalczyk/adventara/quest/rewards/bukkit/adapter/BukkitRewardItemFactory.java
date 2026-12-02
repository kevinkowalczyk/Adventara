package io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItemEnchantment;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.bukkit.inventory.meta.ItemMeta;

/** Creates Bukkit item stacks from reward item definitions. */
@org.springframework.stereotype.Component
public class BukkitRewardItemFactory {

    /**
     * @param amount total number of items, split into stacks of the item's maximum size
     * @return the stacks, or empty when the item or an enchantment is unknown on this server
     */
    public Optional<List<ItemStack>> create(RewardItem item, int amount) {
        Optional<ItemType> type = BukkitRewardItemTypeCatalog.itemType(item.item());
        if (type.isEmpty()) {
            return Optional.empty();
        }
        Optional<ItemStack> template = template(type.get(), item);
        if (template.isEmpty()) {
            return Optional.empty();
        }
        int maxStackSize = Math.max(1, type.get().getMaxStackSize());
        List<ItemStack> stacks = new ArrayList<>();
        for (int remaining = amount; remaining > 0; remaining -= maxStackSize) {
            ItemStack stack = template.get().clone();
            stack.setAmount(Math.min(remaining, maxStackSize));
            stacks.add(stack);
        }
        return Optional.of(stacks);
    }

    private static Optional<ItemStack> template(ItemType type, RewardItem item) {
        ItemStack stack = type.createItemStack();
        ItemMeta meta = stack.getItemMeta();
        item.displayName().ifPresent(name -> meta.displayName(Component.text(name)));
        for (RewardItemEnchantment enchantment : item.enchantments()) {
            Optional<Enchantment> bukkitEnchantment = BukkitRewardItemTypeCatalog.enchantment(enchantment.key());
            if (bukkitEnchantment.isEmpty()) {
                return Optional.empty();
            }
            meta.addEnchant(bukkitEnchantment.get(), enchantment.level(), true);
        }
        stack.setItemMeta(meta);
        return Optional.of(stack);
    }
}
