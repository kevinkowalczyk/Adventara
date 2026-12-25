package io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.InventoryRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;

/** Grants item rewards to players in their current Paper-owned region. */
@Component
@RequiredArgsConstructor
public class BukkitInventoryRewardAdapter implements InventoryRewardPort {

    private final BukkitRewardItemFactory itemFactory;

    @Override
    public RewardDeliveryResult checkPlayer(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return playerAvailability(Bukkit.getPlayer(playerId));
    }

    @Override
    public RewardDeliveryResult grantItems(UUID playerId, RewardItem item, int amount) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(item, "item");
        if (amount < 1) {
            return RewardDeliveryResult.rejected("Item reward amount must be positive");
        }

        Player player = Bukkit.getPlayer(playerId);
        RewardDeliveryResult availability = playerAvailability(player);
        if (availability.status() != RewardDeliveryStatus.SUCCESS) {
            return availability;
        }

        try {
            Optional<List<ItemStack>> reward = itemFactory.create(item, amount);
            if (reward.isEmpty()) {
                return RewardDeliveryResult.rejected("Reward item " + item.id() + " is unknown on this server");
            }

            player.getInventory().addItem(reward.get().toArray(ItemStack[]::new)).values().forEach(
                    leftover -> player.getWorld().dropItem(player.getLocation(), leftover));
            return RewardDeliveryResult.success();
        } catch (RuntimeException failure) {
            String detail = "Item reward may be partially applied: " + failureMessage(failure);
            Bukkit.getLogger().log(Level.SEVERE, detail, failure);
            return RewardDeliveryResult.uncertain(detail);
        }
    }

    /** Rejects unavailable players and wrong-region calls before accessing owned state. */
    private RewardDeliveryResult playerAvailability(Player player) {
        if (player == null || !player.isOnline()) {
            return RewardDeliveryResult.playerUnavailable();
        }
        if (!Bukkit.isOwnedByCurrentRegion(player)) {
            return RewardDeliveryResult.rejected("Current execution does not own player region");
        }
        return RewardDeliveryResult.success();
    }

    /** Supplies a diagnostic even when the provider throws an exception without a message. */
    private static String failureMessage(RuntimeException failure) {
        String message = failure.getMessage();
        return message == null || message.isBlank()
                ? failure.getClass().getSimpleName()
                : message;
    }
}
