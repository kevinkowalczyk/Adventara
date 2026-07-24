package de.htwsaar.stl.questplugin.minecraft.eventlistener.logic;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.events.PlayerLeftEvent;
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
public class QuestProgressUnloader {

    private final QuestProgressDao questProgressDao;
    private final QuestProgressCache cache;
    private final EventBus eventBus;
    private final JavaPlugin plugin;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onPlayerLeave(PlayerLeftEvent event) {
        UUID player = event.getPlayer();
        Map<String, QuestProgress> progress = cache.remove(player);

        if (!progress.isEmpty()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () ->
                    progress.forEach((questName, questProgress) ->
                            questProgressDao.saveQuestProgress(player, questName, questProgress)));
        }
    }
}