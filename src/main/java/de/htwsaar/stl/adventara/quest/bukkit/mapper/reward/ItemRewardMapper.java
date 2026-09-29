package de.htwsaar.stl.adventara.quest.bukkit.mapper.reward;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.domain.model.Reward;
import de.htwsaar.stl.adventara.quest.domain.rewards.RewardMapper;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
public class ItemRewardMapper implements RewardMapper<ItemStack> {

    private final Map<RewardType, ItemStack> template = new EnumMap<>(RewardType.class);

    public ItemRewardMapper() {
        template.put(RewardType.EXCALIBUR, buildExcalibur());
        template.put(RewardType.BREAD, new ItemStack(Material.BREAD));
        template.put(RewardType.STEAK, new ItemStack(Material.COOKED_BEEF));
        template.put(RewardType.FISH, new ItemStack(Material.TROPICAL_FISH));
        template.put(RewardType.MONEY, new ItemStack(Material.GOLD_NUGGET));
        template.put(RewardType.IRON_INGOT, new ItemStack(Material.IRON_INGOT));
        template.put(RewardType.EMERALD, new ItemStack(Material.EMERALD));
        template.put(RewardType.DIAMOND, new ItemStack(Material.DIAMOND));
    }

    @Override
    public Optional<ItemStack> map(Reward reward) {
        ItemStack template = this.template.get(reward.getName());

        if (template == null) {
            return Optional.empty();
        }

        ItemStack item = template.clone();
        item.setAmount(reward.getAmount());
        return Optional.of(item);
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
