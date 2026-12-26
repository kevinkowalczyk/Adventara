package io.github.kevinkowalczyk.adventara.npc.bukkit.listener;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationStatus;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcPresentationUseCase;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.concurrent.CompletionStage;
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
public class NpcSpawner implements Listener {

    private final NpcPresentationUseCase presentationService;
    /** The catalogue is fixed at startup. Without NPCs, chunks need no work at all. */
    private final boolean hasNpcs;

    public NpcSpawner(NpcPresentationUseCase presentationService, NpcCatalogQuery npcs) {
        this.presentationService = presentationService;
        this.hasNpcs = !npcs.all().isEmpty();
    }

    /** Initializes already loaded chunks after this listener has been registered. */
    public void initialize() {
        if (!hasNpcs) {
            return;
        }
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                initializeChunk(chunk);
            }
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (hasNpcs) {
            initializeChunk(event.getChunk());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkUnload(ChunkUnloadEvent event) {
        if (!hasNpcs) {
            return;
        }
        Chunk chunk = event.getChunk();
        observe("remove", presentationService.removeChunk(
                chunk.getWorld().getName(), chunk.getX(), chunk.getZ())
        );
    }

    /** Stops queued creation work before requesting removal of tracked presentations. */
    @PreDestroy
    public void destroy() {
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
            CompletionStage<Map<NpcId, NpcPresentationResult>> pending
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
