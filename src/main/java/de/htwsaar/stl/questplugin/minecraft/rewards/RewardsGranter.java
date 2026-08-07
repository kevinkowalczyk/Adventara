package de.htwsaar.stl.questplugin.minecraft.rewards;

import de.htwsaar.stl.questplugin.minecraft.VaultHook;
import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import de.htwsaar.stl.questplugin.rewards.RewardMapper;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class RewardsGranter {

    private final RewardMapper<ItemStack> rewardMapper;
    private final VaultHook vaultHook;

    public void grantRewards(UUID playerId, Quest quest) {
        Player player = Bukkit.getPlayer(playerId);

        if (player == null) {
            return;
        }

        for (Reward reward : quest.getRewards()) {
            int amount =  reward.getAmount();

            if (reward.getName() == RewardType.MONEY) {
                vaultHook.deposit(player, amount);
                continue;
            }

            ItemStack item = rewardMapper.map(reward);
            Map<Integer, ItemStack> leftOvers = player.getInventory().addItem(item);

            leftOvers.values()
                    .forEach(left ->
                            player.getWorld().dropItem(player.getLocation(), left)
                    );
        }
    }
}