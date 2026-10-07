package de.htwsaar.stl.adventara.encounters.bukkit;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.encounters.domain.exception.EncounterSpawnException;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterCenter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterSpawn;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterEntitySpawner;
import de.htwsaar.stl.adventara.quest.bukkit.mapper.registry.QuestTargetRegistry;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

/** Loads chunks asynchronously; terrain and spawning belong to regions, removal to entities. */
@Slf4j
@Component
public class BukkitEncounterEntitySpawner implements EncounterEntitySpawner, Listener {

    private static final int MAX_POSITION_ATTEMPTS = 16;
    private final JavaPlugin plugin;
    private final PlatformTaskScheduler scheduler;
    private final QuestTargetRegistry targets;
    private final EncounterSpawnPositions positions;
    private final NamespacedKey sessionKey;
    private final NamespacedKey playerKey;
    private final NamespacedKey encounterKey;
    private final ConcurrentMap<UUID, Entity> entities = new ConcurrentHashMap<>();

    public BukkitEncounterEntitySpawner(
            JavaPlugin plugin,
            QuestTargetRegistry targets,
            EncounterSpawnPositions positions,
            PlatformTaskScheduler scheduler
    ) {
        this.plugin = plugin;
        this.targets = targets;
        this.positions = positions;
        this.scheduler = scheduler;
        sessionKey = new NamespacedKey(plugin, "encounter_session");
        playerKey = new NamespacedKey(plugin, "encounter_player");
        encounterKey = new NamespacedKey(plugin, "encounter_id");
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        entities.remove(event.getEntity().getUniqueId(), event.getEntity());
    }

    @EventHandler
    public void onEntityRemoved(EntityRemoveEvent event) {
        entities.remove(event.getEntity().getUniqueId(), event.getEntity());
    }

    @Override
    public CompletionStage<UUID> spawn(
            EncounterSession session,
            EncounterSpawn spawn,
            QuestTargetType target
    ) {
        CompletableFuture<UUID> result = new CompletableFuture<>();
        try {
            World world = Bukkit.getWorld(spawn.world());
            if (world == null) {
                throw new IllegalStateException("Encounter world is not loaded: " + spawn.world());
            }
            EntityType type = resolveEntityType(target);
            findSpawnPosition(session, spawn, world, type, MAX_POSITION_ATTEMPTS, result);
        } catch (RuntimeException failure) {
            result.completeExceptionally(failure);
        }
        return result.minimalCompletionStage();
    }

    private EntityType resolveEntityType(QuestTargetType target) {
        List<EntityType> sources = targets.getEntitySources(target);
        if (sources.isEmpty() || !sources.getFirst().isSpawnable()) {
            throw new IllegalArgumentException(
                    "No spawnable entity for encounter target: " + target);
        }
        return sources.getFirst();
    }

    private void findSpawnPosition(
            EncounterSession session,
            EncounterSpawn spawn,
            World world,
            EntityType type,
            int attempts,
            CompletableFuture<UUID> result
    ) {
        if (attempts == 0) {
            result.completeExceptionally(
                    new IllegalStateException(
                            "No safe surface position in encounter spawn area: " + session.encounterId()
                    )
            );
            return;
        }

        EncounterCenter point = positions.select(spawn);

        int blockX = checkedBlockCoordinate(point.x());
        int blockZ = checkedBlockCoordinate(point.z());

        world.getChunkAtAsync(blockX >> 4, blockZ >> 4, true).whenComplete((chunk, failure) -> {
            if (failure != null) {
                result.completeExceptionally(failure);
                return;
            }
            try {
                Bukkit.getRegionScheduler().execute(plugin, world, blockX >> 4, blockZ >> 4,
                        () -> spawnOnSurface(session, spawn, world, type, point, attempts, result));
            } catch (RuntimeException schedulingFailure) {
                result.completeExceptionally(schedulingFailure);
            }
        });
    }

    private void spawnOnSurface(
            EncounterSession session,
            EncounterSpawn spawn,
            World world,
            EntityType type,
            EncounterCenter point,
            int attempts,
            CompletableFuture<UUID> result
    ) {
        try {
            Location location = surfaceLocation(world, point);
            if (location == null) {
                findSpawnPosition(session, spawn, world, type, attempts - 1, result);
                return;
            }
            spawnEntity(session, world, type, location, result);
        } catch (RuntimeException failure) {
            result.completeExceptionally(failure);
        }
    }

    private Location surfaceLocation(World world, EncounterCenter point) {
        int x = checkedBlockCoordinate(point.x());
        int z = checkedBlockCoordinate(point.z());

        int groundY = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        if (groundY < world.getMinHeight() || groundY + 2 >= world.getMaxHeight()) {
            return null;
        }
        Block ground = world.getBlockAt(x, groundY, z);
        Block feet = world.getBlockAt(x, groundY + 1, z);
        Block head = world.getBlockAt(x, groundY + 2, z);
        if (!ground.getType().isOccluding() || isHazard(ground.getType())
                || !isClear(feet) || !isClear(head)) {
            return null;
        }
        // Keep the selected X/Z instead of snapping to block centers outside small radii.
        Location location = new Location(world, point.x(), groundY + 1, point.z());
        return world.getWorldBorder().isInside(location) ? location : null;
    }

    private boolean isClear(Block block) {
        return block.isPassable() && !block.isLiquid() && !isHazard(block.getType());
    }

    private boolean isHazard(Material material) {
        return switch (material) {
            case MAGMA_BLOCK, CACTUS, CAMPFIRE, SOUL_CAMPFIRE, POWDER_SNOW,
                    FIRE, SOUL_FIRE, WITHER_ROSE, SWEET_BERRY_BUSH -> true;
            default -> false;
        };
    }

    private void spawnEntity(
            EncounterSession session,
            World world,
            EntityType type,
            Location location,
            CompletableFuture<UUID> result
    ) {
        AtomicReference<Entity> partialEntity = new AtomicReference<>();
        try {
            Entity entity = world.spawnEntity(location, type, SpawnReason.CUSTOM, spawned -> {
                partialEntity.set(spawned);
                assignSession(spawned, session);
            });
            if (!entity.isValid()) {
                throw new IllegalStateException("Encounter entity spawn was cancelled");
            }
            entities.put(entity.getUniqueId(), entity);
            if (session.entityIds().isEmpty()) {
                log.info("First enemy for encounter {} (session {}): {} in {} at {}, {}, {}; "
                                + "difficulty {}",
                        session.encounterId(), session.id(), type, world.getName(),
                        location.getX(), location.getY(), location.getZ(), world.getDifficulty());
            }
            result.complete(entity.getUniqueId());
        } catch (RuntimeException failure) {
            rollbackPartialSpawn(partialEntity.get(), failure, result);
        }
    }

    private void assignSession(Entity entity, EncounterSession session) {
        var data = entity.getPersistentDataContainer();
        data.set(sessionKey, PersistentDataType.STRING, session.id().toString());
        data.set(playerKey, PersistentDataType.STRING, session.playerId().toString());
        data.set(encounterKey, PersistentDataType.STRING, session.encounterId());
        // Encounter entities are runtime state and must not survive a server restart.
        entity.setPersistent(false);
        if (entity instanceof Mob mob) {
            mob.setRemoveWhenFarAway(false);
        }
    }

    private void rollbackPartialSpawn(
            Entity entity,
            RuntimeException failure,
            CompletableFuture<UUID> result
    ) {
        if (entity != null) {
            try {
                // A partial spawn has not left its owning region yet.
                entity.remove();
            } catch (RuntimeException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
                entities.put(entity.getUniqueId(), entity);
                result.completeExceptionally(
                        new EncounterSpawnException(entity.getUniqueId(), failure));
                return;
            }
        }
        result.completeExceptionally(failure);
    }

    @Override
    public CompletionStage<Void> remove(UUID entityId) {
        Entity entity = entities.get(entityId);
        if (entity == null) {
            return CompletableFuture.completedStage(null);
        }

        CompletableFuture<Void> result = new CompletableFuture<>();
        Runnable removed = () -> {
            entities.remove(entityId, entity);
            result.complete(null);
        };
        Runnable retired = () -> {
            // Retired callbacks run in critical entity code. Dispatch future continuations away
            // from that context: callers could otherwise start new encounters and load chunks.
            entities.remove(entityId, entity);
            try {
                scheduler.executeAsync(() -> result.complete(null));
            } catch (RuntimeException unavailableScheduler) {
                // Removal is confirmed even during shutdown. Only settle the Java future here,
                // using a fallback executor when the plugin's scheduler no longer accepts tasks.
                result.completeAsync(() -> null);
            }
        };
        try {
            boolean scheduled = entity.getScheduler().execute(plugin, () -> {
                try {
                    entity.remove();
                    removed.run();
                } catch (RuntimeException failure) {
                    result.completeExceptionally(failure);
                }
            }, retired, 1L);
            if (!scheduled) {
                retired.run();
            }
        } catch (RuntimeException failure) {
            result.completeExceptionally(failure);
        }
        return result.minimalCompletionStage();
    }

    private static int checkedBlockCoordinate(double coordinate) {
        if (!Double.isFinite(coordinate) || coordinate < -30_000_000 || coordinate >= 30_000_000) {
            throw new IllegalArgumentException(
                    "Spawn coordinate outside world bounds: " + coordinate);
        }
        return (int) Math.floor(coordinate);
    }
}
