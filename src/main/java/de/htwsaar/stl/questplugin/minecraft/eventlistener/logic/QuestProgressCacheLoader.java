package de.htwsaar.stl.questplugin.minecraft.eventlistener.logic;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class QuestProgressCacheLoader {

    private final QuestProgressDao questProgressDao;
    private final QuestProgressCache cache;
    private final EventBus eventBus;
    private final JavaPlugin plugin;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onPlayerJoinedEvent(PlayerJoinedEvent event) {
        UUID player = event.getPlayer();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Map<String, QuestProgress> loaded = questProgressDao.getActiveQuestProgress(player);
            Bukkit.getScheduler().runTask(plugin, () -> cache.putAll(player, loaded));
        });
    }
}