package io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.bukkit.VaultHook;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingEconomy;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Tests the external Vault provider boundary while keeping Bukkit objects real under MockBukkit. */
class BukkitEconomyRewardAdapterTest extends MockBukkitTestBase {

    private PlayerMock player;
    private VaultHook vaultHook;
    private BukkitEconomyRewardAdapter adapter;

    @BeforeEach
    void setUp() {
        player = server.addPlayer();
        vaultHook = new VaultHook();
        adapter = new BukkitEconomyRewardAdapter(vaultHook);
    }

    @Nested
    class Deposit {

        @Test
        void reportsEconomyUnavailableWithoutARegisteredProvider() {
            // Act
            var result = adapter.deposit(player.getUniqueId(), 25);

            // Assert
            assertThat(result.status()).isEqualTo(RewardDeliveryStatus.ECONOMY_UNAVAILABLE);
        }

        @Test
        void reportsOfflinePlayersBeforeLookingForEconomy() {
            // Arrange
            var playerId = player.getUniqueId();

            // Act
            boolean disconnected = player.disconnect();

            // Assert
            assertThat(disconnected).isTrue();

            // Act
            var result = adapter.deposit(playerId, 25);

            // Assert
            assertThat(result.status()).isEqualTo(RewardDeliveryStatus.PLAYER_UNAVAILABLE);
        }

        @Test
        void returnsSuccessForARegisteredProvider() {
            // Arrange
            RecordingEconomy economy = registerEconomy();
            economy.setDepositResponse(new EconomyResponse(
                    25.0, 25.0, EconomyResponse.ResponseType.SUCCESS, null));

            // Act
            var result = adapter.deposit(player.getUniqueId(), 25);

            // Assert
            assertThat(result.status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
            assertThat(economy.deposits()).containsExactly(
                    new RecordingEconomy.Deposit(player.getName(), 25.0));
        }

        @Test
        void preservesAProviderRejectionWithoutFallback() {
            // Arrange
            RecordingEconomy economy = registerEconomy();
            economy.setDepositResponse(new EconomyResponse(
                    0.0, 0.0, EconomyResponse.ResponseType.FAILURE, "account is closed"));

            // Act
            var result = adapter.deposit(player.getUniqueId(), 25);

            // Assert
            assertThat(result.status()).isEqualTo(RewardDeliveryStatus.REJECTED);
            assertThat(result.detail()).contains("account is closed");
            assertThat(economy.deposits()).containsExactly(
                    new RecordingEconomy.Deposit(player.getName(), 25.0));
        }

        @Test
        void isUncertainWhenTheProviderGivesNoAnswer() {
            // Arrange
            registerEconomy().setDepositResponse(null);

            // Act
            var result = adapter.deposit(player.getUniqueId(), 25);

            // Assert
            assertThat(result.status()).isEqualTo(RewardDeliveryStatus.UNCERTAIN);
        }

        @Test
        void isUncertainWhenTheProviderThrows() {
            // Arrange
            Economy economy = mock(Economy.class);
            when(economy.depositPlayer(any(OfflinePlayer.class), anyDouble()))
                    .thenThrow(new IllegalStateException("connection lost"));
            register(economy);

            // Act
            var result = adapter.deposit(player.getUniqueId(), 25);

            // Assert
            assertThat(result.status()).isEqualTo(RewardDeliveryStatus.UNCERTAIN);
            assertThat(result.detail()).contains("connection lost");
        }
    }

    private RecordingEconomy registerEconomy() {
        RecordingEconomy economy = new RecordingEconomy();
        register(economy);
        return economy;
    }

    private void register(Economy economy) {
        server.getServicesManager().register(Economy.class, economy, plugin, ServicePriority.Normal);
        vaultHook.setupEconomy();
    }
}
