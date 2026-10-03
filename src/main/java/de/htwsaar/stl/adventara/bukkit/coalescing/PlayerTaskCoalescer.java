package de.htwsaar.stl.adventara.bukkit.coalescing;

import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class PlayerTaskCoalescer {

    private final JavaPlugin plugin;

    private final Set<TaskKey> scheduled =
            ConcurrentHashMap.newKeySet();

    public void scheduleNextTick(
            Player player,
            Channel channel,
            Runnable task
    ) {
        TaskKey key = new TaskKey(player.getUniqueId(), channel);

        if (!scheduled.add(key)) {
            return;
        }

        player.getScheduler().runDelayed(
                plugin,
                ignored -> {
                    try {
                        task.run();
                    } finally {
                        scheduled.remove(key);
                    }
                },
                null,
                2L
        );
    }

    public void cancel(
            UUID playerId,
            Channel channel
    ) {
        scheduled.remove(
                new TaskKey(playerId, channel)
        );
    }

    private record TaskKey(
            UUID playerId,
            Channel channel
    ) {}

    public enum Channel {
        BOSS_BAR,
        QUEST_SCOREBOARD
    }

}
