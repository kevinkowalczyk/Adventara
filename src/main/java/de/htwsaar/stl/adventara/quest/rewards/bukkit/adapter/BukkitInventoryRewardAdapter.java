package de.htwsaar.stl.adventara.quest.rewards.bukkit.adapter;

import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryResult;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import de.htwsaar.stl.adventara.quest.rewards.application.port.InventoryRewardPort;
import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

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
    public RewardDeliveryResult grantItems(UUID playerId, RewardType type, int amount) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(type, "type");
        if (amount < 1) {
            return RewardDeliveryResult.failed("Item reward amount must be positive");
        }

        Player player = Bukkit.getPlayer(playerId);
        RewardDeliveryResult availability = playerAvailability(player);
        if (availability.status() != RewardDeliveryStatus.SUCCESS) {
            return availability;
        }

        try {
            Optional<ItemStack> reward = itemFactory.create(type, amount);
            if (reward.isEmpty()) {
                return RewardDeliveryResult.failed("No Bukkit item is configured for " + type);
            }

            player.getInventory().addItem(reward.get()).values().forEach(
                    leftover -> player.getWorld().dropItem(player.getLocation(), leftover));
            return RewardDeliveryResult.success();
        } catch (RuntimeException failure) {
            String detail = "Item reward may be partially applied: " + failureMessage(failure);
            Bukkit.getLogger().log(Level.SEVERE, detail, failure);
            return RewardDeliveryResult.failed(detail);
        }
    }

    /** Rejects unavailable players and wrong-region calls before accessing owned state. */
    private RewardDeliveryResult playerAvailability(Player player) {
        if (player == null || !player.isOnline()) {
            return RewardDeliveryResult.playerUnavailable();
        }
        if (!Bukkit.isOwnedByCurrentRegion(player)) {
            return RewardDeliveryResult.failed("Current execution does not own player region");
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
