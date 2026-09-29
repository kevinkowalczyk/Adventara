package de.htwsaar.stl.adventara.quest.bukkit.rewards;

import de.htwsaar.stl.adventara.bukkit.VaultHook;
import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.Reward;
import de.htwsaar.stl.adventara.quest.domain.rewards.RewardMapper;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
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

    private final RewardMapper<ItemStack> itemRewardMapper;
    private final RewardMapper<SkillType> abilityRewardMapper;
    private final VaultHook vaultHook;
    private final SkillProgressionService skillProgressionService;

    public void grantRewards(UUID playerId, Quest quest) {
        Player player = Bukkit.getPlayer(playerId);

        if (player == null) {
            return;
        }

        for (Reward reward : quest.getRewards()) {
            int amount =  reward.getAmount();

            if (reward.getName() == RewardType.MONEY && vaultHook.hasEconomy()) {
                vaultHook.getEconomy().depositPlayer(player, amount);
                continue;
            }

            itemRewardMapper.map(reward).ifPresent(item -> {
                Map<Integer, ItemStack> leftOvers = player.getInventory().addItem(item);

                leftOvers.values()
                        .forEach(left ->
                                player.getWorld().dropItem(player.getLocation(), left)
                        );
            });

            abilityRewardMapper.map(reward).ifPresent(ability -> {
                skillProgressionService.addExperience(playerId, reward.getAmount(), ability, XpSource.QUEST_REWARD);
            });
        }
    }
}