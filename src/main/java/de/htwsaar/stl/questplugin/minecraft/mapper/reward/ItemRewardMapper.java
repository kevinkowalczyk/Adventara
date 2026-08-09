package de.htwsaar.stl.questplugin.minecraft.mapper.reward;

import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import de.htwsaar.stl.questplugin.rewards.RewardMapper;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

@Component
public class ItemRewardMapper implements RewardMapper<ItemStack> {

    private final Map<RewardType, ItemStack> template = new EnumMap<>(RewardType.class);

    public ItemRewardMapper() {
        template.put(RewardType.EXCALIBUR, buildExcalibur());
        template.put(RewardType.STEAK, new ItemStack(Material.COOKED_BEEF));
        template.put(RewardType.FISH, new ItemStack(Material.TROPICAL_FISH));
        template.put(RewardType.MONEY, new ItemStack(Material.GOLD_NUGGET));
    }

    @Override
    public ItemStack map(Reward reward) {
        ItemStack template = this.template.get(reward.getName());

        if (template == null) {
            throw new IllegalStateException("No item mapping defined for " + reward.getName());
        }

        ItemStack item = template.clone();
        item.setAmount(reward.getAmount());
        return item;
    }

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