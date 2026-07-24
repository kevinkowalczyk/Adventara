package de.htwsaar.stl.questplugin.minecraft.mapper;

import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class RewardsMapper {

    private final Map<RewardType, ItemStack> mapper = Map.of(

    );

    public ItemStack getItem(RewardType rewardType) {
        return mapper.get(rewardType);
    }
}