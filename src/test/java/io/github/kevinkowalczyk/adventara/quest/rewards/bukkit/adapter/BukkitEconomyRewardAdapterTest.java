package io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.VaultHook;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingEconomy;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.BeforeEach;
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

    @Test
    void deposit_ShouldReportEconomyUnavailableWithoutARegisteredProvider() {
        var result = adapter.deposit(player.getUniqueId(), 25);

        assertThat(result.status()).isEqualTo(RewardDeliveryStatus.ECONOMY_UNAVAILABLE);
    }

    @Test
    void deposit_ShouldReportOfflinePlayersBeforeLookingForEconomy() {
        var playerId = player.getUniqueId();
        assertThat(player.disconnect()).isTrue();

        var result = adapter.deposit(playerId, 25);

        assertThat(result.status()).isEqualTo(RewardDeliveryStatus.PLAYER_UNAVAILABLE);
    }

    @Test
    void deposit_ShouldReturnSuccessForARegisteredProvider() {
        RecordingEconomy economy = registerEconomy();
        economy.setDepositResponse(new EconomyResponse(
                25.0, 25.0, EconomyResponse.ResponseType.SUCCESS, null));

        var result = adapter.deposit(player.getUniqueId(), 25);

        assertThat(result.status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
        assertThat(economy.deposits()).containsExactly(
                new RecordingEconomy.Deposit(player.getName(), 25.0));
    }

    @Test
    void deposit_ShouldPreserveAProviderRejectionWithoutFallback() {
        RecordingEconomy economy = registerEconomy();
        economy.setDepositResponse(new EconomyResponse(
                0.0, 0.0, EconomyResponse.ResponseType.FAILURE, "account is closed"));

        var result = adapter.deposit(player.getUniqueId(), 25);

        assertThat(result.status()).isEqualTo(RewardDeliveryStatus.FAILED);
        assertThat(result.detail()).contains("account is closed");
        assertThat(economy.deposits()).containsExactly(
                new RecordingEconomy.Deposit(player.getName(), 25.0));
    }

    private RecordingEconomy registerEconomy() {
        RecordingEconomy economy = new RecordingEconomy();
        server.getServicesManager().register(Economy.class, economy, plugin, ServicePriority.Normal);
        vaultHook.setupEconomy();
        return economy;
    }
}
