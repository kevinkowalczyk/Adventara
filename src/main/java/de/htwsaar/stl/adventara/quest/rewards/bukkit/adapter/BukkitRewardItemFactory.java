package de.htwsaar.stl.adventara.quest.rewards.bukkit.adapter;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Creates Bukkit item stacks for item-based quest rewards. */
@Component
public class BukkitRewardItemFactory {

    private final Map<RewardType, ItemStack> templates = new EnumMap<>(RewardType.class);

    public BukkitRewardItemFactory() {
        templates.put(RewardType.EXCALIBUR, buildExcalibur());
        templates.put(RewardType.BREAD, new ItemStack(Material.BREAD));
        templates.put(RewardType.STEAK, new ItemStack(Material.COOKED_BEEF));
        templates.put(RewardType.FISH, new ItemStack(Material.TROPICAL_FISH));
        templates.put(RewardType.MONEY, new ItemStack(Material.GOLD_NUGGET));
        templates.put(RewardType.IRON_INGOT, new ItemStack(Material.IRON_INGOT));
        templates.put(RewardType.EMERALD, new ItemStack(Material.EMERALD));
        templates.put(RewardType.DIAMOND, new ItemStack(Material.DIAMOND));
    }

    /**
     * Creates the requested quantity of the item represented by the reward type.
     *
     * @param type reward type to create
     * @param amount quantity to create
     * @return a fresh stack, or empty when the reward is not an item reward
     */
    public Optional<ItemStack> create(RewardType type, int amount) {
        ItemStack template = templates.get(type);
        if (template == null) {
            return Optional.empty();
        }

        ItemStack item = template.clone();
        item.setAmount(amount);
        return Optional.of(item);
    }

    /** Preserves the special sword name and enchantments in a template cloned for each grant. */
    private ItemStack buildExcalibur() {
        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = sword.getItemMeta();

        meta.displayName(net.kyori.adventure.text.Component.text("Excalibur"));
        meta.addEnchant(Enchantment.SHARPNESS, 5, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        sword.setItemMeta(meta);
        return sword;
    }
}
