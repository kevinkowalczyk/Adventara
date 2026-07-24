package de.htwsaar.stl.questplugin.minecraft.eventlistener.logic;

import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestProgressAutosaveTask {

    private final QuestProgressDao questProgressDao;
    private final QuestProgressCache cache;
    private final JavaPlugin plugin;

    public void start() {
        long fiveMinutesInTicks = 20L * 60 * 5;

        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin,
                this::saveAll,
                fiveMinutesInTicks,
                fiveMinutesInTicks);
    }

    public void saveAll() {
        cache.getAllCached().forEach((player, progressByQuest) ->
            progressByQuest.forEach((questName, progress) ->
                    questProgressDao.saveQuestProgress(player, questName, progress))
        );
    }
}
