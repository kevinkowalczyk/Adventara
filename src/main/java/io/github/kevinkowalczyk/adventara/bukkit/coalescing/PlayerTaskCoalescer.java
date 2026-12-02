package io.github.kevinkowalczyk.adventara.bukkit.coalescing;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PlayerTaskCoalescer {

    private final JavaPlugin plugin;

    private final TaskTicketRegistry<TaskKey> tickets = new TaskTicketRegistry<>();

    public void scheduleNextTick(
            Player player,
            Channel channel,
            Runnable task
    ) {
        TaskKey key = new TaskKey(player.getUniqueId(), channel);
        Optional<TaskTicketRegistry.Ticket> acquired = tickets.acquire(key);
        if (acquired.isEmpty()) {
            return;
        }
        TaskTicketRegistry.Ticket ticket = acquired.get();

        ScheduledTask scheduledTask;
        try {
            scheduledTask = player.getScheduler().runDelayed(
                    plugin,
                    ignored -> {
                        try {
                            if (tickets.isCurrent(key, ticket)
                                    && Bukkit.getPlayer(player.getUniqueId()) == player) {
                                task.run();
                            }
                        } finally {
                            tickets.release(key, ticket);
                        }
                    },
                    () -> tickets.release(key, ticket),
                    2L);
        } catch (RuntimeException exception) {
            tickets.release(key, ticket);
            throw exception;
        }
        tickets.releaseUnlessScheduled(key, ticket, scheduledTask != null);
    }

    public void cancel(
            UUID playerId,
            Channel channel
    ) {
        tickets.cancel(new TaskKey(playerId, channel));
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
