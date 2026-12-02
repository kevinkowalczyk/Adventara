package io.github.kevinkowalczyk.adventara.bukkit;

import lombok.Getter;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.springframework.stereotype.Component;

/** Looks up the Vault economy once the server has loaded; permissions use Bukkit directly. */
@Component
public class VaultHook implements Listener {

    @Getter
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
            Bukkit.getLogger().warning("Economy setup failed!");
            return;
        }
        Bukkit.getLogger().info("Economy Registered!");
        economy = rsp.getProvider();
    }

    public boolean hasEconomy() {
        return economy != null;
    }
}