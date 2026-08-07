package de.htwsaar.stl.questplugin.minecraft;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.springframework.stereotype.Component;

@Component
public class VaultHook implements Listener {

    private Economy economy;

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        setupEconomy();
    }

    public void setupEconomy() {
        RegisteredServiceProvider<Economy> rsp =
                Bukkit.getServer()
                        .getServicesManager()
                        .getRegistration(Economy.class);

        if (rsp == null) {
            Bukkit.getLogger().warning("RSP is null!");
            return;
        }
        Bukkit.getLogger().info("Economy Registered!");
        economy = rsp.getProvider();
    }

    public boolean hasEconomy() {
        return economy != null;
    }

    public double getBalance(OfflinePlayer target) {
        checkEconomy();

        return economy.getBalance(target);
    }

    public EconomyResponse withdraw(OfflinePlayer target, double amount) {
        checkEconomy();

        return economy.withdrawPlayer(target, amount);
    }

    public EconomyResponse deposit(OfflinePlayer target, double amount) {
        checkEconomy();

        return economy.depositPlayer(target, amount);
    }

    public String formatCurrency(double amount) {
        checkEconomy();

        return economy.format(amount);
    }

    private void checkEconomy() {
        if (!hasEconomy()) {
            throw new IllegalStateException("Vault Economy not found!.");
        }
    }
}
