package de.htwsaar.stl.questplugin.minecraft.rewards;

import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.rewards.RewardMapper;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class RewardsGranter {

    private final RewardMapper<ItemStack> rewardMapper;

    public void grantRewards(UUID playerId, Quest quest) {
        List<ItemStack> items = quest.getRewards()
                .stream()
                .filter(x -> !x.getName().equals(RewardType.MONEY))
                .map(rewardMapper::map)
                .toList();

        Player player = Bukkit.getPlayer(playerId);

        if (player == null) {
            return;
        }

        Map<Integer, ItemStack> leftOvers = player.getInventory().addItem(items.toArray(new ItemStack[0]));

        for (ItemStack left : leftOvers.values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
        // TODO: add money
    }
}