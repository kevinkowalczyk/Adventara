package de.htwsaar.stl.adventara.npc.bukkit;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@org.springframework.stereotype.Component
public class NpcSpawner implements Listener {

    private final NpcRepository npcRepository;
    private final Map<String, Entity> spawnedNpcs = new HashMap<>(); // npcId -> Entity

    private final NamespacedKey NPC_ID_KEY;

    public NpcSpawner(JavaPlugin plugin, NpcRepository npcRepository) {
        this.npcRepository = npcRepository;
        this.NPC_ID_KEY = NpcKeys.npcId(plugin);
    }

    @PostConstruct
    private void init() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                spawnNpcsInChunk(chunk);
            }
        }
    }

    @PreDestroy
    private void destroy() {
        log.info("Despawning {} NPCS... ", spawnedNpcs.size());

        for (String npcId : new ArrayList<>(spawnedNpcs.keySet())) {
            despawnNpc(npcId);
        }

        spawnedNpcs.clear();
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        spawnNpcsInChunk(event.getChunk());
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        despawnNpcsInChunk(event.getChunk());
    }

    private void spawnNpcsInChunk(Chunk chunk) {
        List<NpcDefinition> nps = npcRepository.findByChunk(
                chunk.getWorld().getName(),
                chunk.getX(),
                chunk.getZ()
        );

        for (NpcDefinition def : nps) {
            Entity existing = spawnedNpcs.get(def.getId());

            if (existing != null && existing.isValid()) {
                continue;
            }

            existing = findExistingNpc(chunk, def.getId());

            if (existing != null) {
                spawnedNpcs.put(def.getId(), existing);
                continue;
            }

            Location loc = new Location(chunk.getWorld(), def.getX(), def.getY(), def.getZ(), (float) def.getYaw(), 0f);

            Entity entity = spawnNpcEntity(loc, def);
            spawnedNpcs.put(def.getId(), entity);
        }
    }

    private void despawnNpcsInChunk(Chunk chunk) {
        List<NpcDefinition> npcs = npcRepository.findByChunk(
                chunk.getWorld().getName(),
                chunk.getX(),
                chunk.getZ()
        );

        for (NpcDefinition def : npcs) {
            despawnNpc(def.getId());
        }
    }

    private Entity spawnNpcEntity(Location loc, NpcDefinition def) {
        Entity entity = loc.getWorld().spawnEntity(loc, EntityType.VILLAGER);
        entity.setInvulnerable(true);
        entity.customName(Component.text(def.getDisplayName()));
        entity.setCustomNameVisible(true);

        if (entity instanceof Mob mob) {
            mob.setAI(false);
        }

        log.info("Spawned Entity {}", def.getId());
        entity.getPersistentDataContainer().set(NPC_ID_KEY, PersistentDataType.STRING, def.getId());

        return entity;
    }

    private void despawnNpc(String npcId) {
        Entity entity = spawnedNpcs.remove(npcId);

        if (entity != null && entity.isValid()) {
            entity.remove();
            log.info("Despawned Entity {}", npcId);
        }
    }

    private Entity findExistingNpc(Chunk chunk, String npcId) {
        for (Entity entity : chunk.getEntities()) {
            String id = entity.getPersistentDataContainer().get(
                    NPC_ID_KEY,
                    PersistentDataType.STRING
            );

            if (npcId.equals(id)) {
                return entity;
            }
        }

        return null;
    }
}