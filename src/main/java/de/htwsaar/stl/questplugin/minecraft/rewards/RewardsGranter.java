package de.htwsaar.stl.questplugin.minecraft.rewards;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.status.QuestCompletedEvent;
import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import de.htwsaar.stl.questplugin.rewards.RewardMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class RewardsGranter {

    private final RewardMapper<ItemStack> rewardMapper;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void grantRewards(QuestCompletedEvent event) {
        List<Reward> rewards = event.getQuest().getRewards();
        List<ItemStack> items = rewards
                .stream()
                .filter(x -> !x.getName().equals(RewardType.MONEY))
                .map(rewardMapper::map)
                .toList();

        Player player = Bukkit.getPlayer(event.getPlayer());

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