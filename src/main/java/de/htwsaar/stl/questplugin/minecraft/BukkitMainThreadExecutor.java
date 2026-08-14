package de.htwsaar.stl.questplugin.minecraft;

import de.htwsaar.stl.questplugin.MainThreadExecutor;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BukkitMainThreadExecutor implements MainThreadExecutor {

    private final JavaPlugin plugin;

    @Override
    public void execute(Runnable task) {
        Bukkit.getScheduler().runTask(plugin, task);
    }
}
