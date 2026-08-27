package de.htwsaar.stl.questplugin.minecraft;

import lombok.Getter;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.springframework.stereotype.Component;

@Component
public class VaultHook implements Listener {

    @Getter
    private Economy economy;
    @Getter
    private Permission permission;

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        setupEconomy();
        setupPermission();
    }

    public void setupPermission() {
        RegisteredServiceProvider<Permission> rsp =
                Bukkit.getServer()
                        .getServicesManager()
                        .getRegistration(Permission.class);

        if (rsp == null) {
            Bukkit.getLogger().warning("Permission setup failed!");
            return;
        }

        Bukkit.getLogger().info("Permission registered");
        permission = rsp.getProvider();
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

    public boolean hasPermission() {
        return permission != null;
    }

    public boolean hasEconomy() {
        return economy != null;
    }
}