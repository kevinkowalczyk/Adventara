package io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.bukkit.VaultHook;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.EconomyRewardPort;
import lombok.RequiredArgsConstructor;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;

/** Deposits quest currency through Vault while the player's region is owned. */
@Component
@RequiredArgsConstructor
public class BukkitEconomyRewardAdapter implements EconomyRewardPort {

    private final VaultHook vaultHook;

    @Override
    public RewardDeliveryResult deposit(UUID playerId, int amount) {
        Objects.requireNonNull(playerId, "playerId");
        if (amount < 1) {
            return RewardDeliveryResult.rejected("Currency reward amount must be positive");
        }

        Player player = Bukkit.getPlayer(playerId);
        RewardDeliveryResult availability = playerAvailability(player);
        if (availability.status() != RewardDeliveryStatus.SUCCESS) {
            return availability;
        }

        Economy economy = vaultHook.getEconomy();
        if (economy == null) {
            return RewardDeliveryResult.economyUnavailable();
        }

        try {
            EconomyResponse response = economy.depositPlayer(player, amount);
            if (response == null) {
                return RewardDeliveryResult.uncertain("Vault returned no response for the deposit");
            }
            if (!response.transactionSuccess()) {
                String detail = response.errorMessage == null || response.errorMessage.isBlank()
                        ? "Vault refused the deposit"
                        : "Vault refused the deposit: " + response.errorMessage;
                return RewardDeliveryResult.rejected(detail);
            }
            return RewardDeliveryResult.success();
        } catch (RuntimeException failure) {
            String detail = "Currency reward may be partially applied: "
                    + failureMessage(failure);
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
