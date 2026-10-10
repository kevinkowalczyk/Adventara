package de.htwsaar.stl.adventara.npc.bukkit;

import de.htwsaar.stl.adventara.npc.application.NpcPresentationResult;
import de.htwsaar.stl.adventara.npc.application.NpcPresentationStatus;
import de.htwsaar.stl.adventara.npc.application.port.inbound.NpcPresentationService;
import de.htwsaar.stl.adventara.npc.bukkit.adapter.BukkitNpcPresentationAdapter;
import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.springframework.stereotype.Component;

/** Bridges loaded chunk lifecycle events to platform-independent NPC coordination. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NpcSpawner implements Listener {

    private final NpcPresentationService presentationService;
    private final BukkitNpcPresentationAdapter presentationAdapter;

    /** Initializes already loaded chunks after this listener has been registered. */
    public void initialize() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                initializeChunk(chunk);
            }
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        initializeChunk(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        observe("remove", presentationService.removeChunk(
                chunk.getWorld().getName(), chunk.getX(), chunk.getZ())
        );
    }

    /** Stops queued creation work before requesting removal of tracked presentations. */
    @PreDestroy
    public void destroy() {
        presentationAdapter.beginShutdown();
        observe("shutdown", presentationService.shutdown());
    }

    /** Passes immutable chunk coordinates to the service without handling live NPC entities. */
    private void initializeChunk(Chunk chunk) {
        observe("initialize", presentationService.initializeChunk(
                chunk.getWorld().getName(), chunk.getX(), chunk.getZ())
        );
    }

    /** Reports the eventual outcome without blocking a region or assuming scheduled work succeeded. */
    private void observe(
            String operation,
            CompletionStage<Map<String, NpcPresentationResult>> pending
    ) {
        pending.whenComplete((results, failure) -> {
            if (failure != null) {
                log.error("NPC presentation {} failed", operation, failure);
                return;
            }
            results.forEach((npcId, result) -> {
                if (result.status() == NpcPresentationStatus.FAILED
                        || result.status() == NpcPresentationStatus.WORLD_UNAVAILABLE) {
                    log.warn("NPC {} could not {}: {}", npcId, operation, result.detail());
                }
            });
        });
    }
}
