package io.github.kevinkowalczyk.adventara.encounters.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.domain.exception.EncounterSpawnException;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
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
    private final EncounterSpawnPositions positions;
    private final EncounterSpawnLocationStrategy spawnLocations;
    private final NamespacedKey sessionKey;
    private final NamespacedKey playerKey;
    private final NamespacedKey encounterKey;
    private final ConcurrentMap<UUID, Entity> entities = new ConcurrentHashMap<>();

    public BukkitEncounterEntitySpawner(
            JavaPlugin plugin,
            EncounterSpawnPositions positions,
            EncounterSpawnLocationStrategy spawnLocations,
            PlatformTaskScheduler scheduler
    ) {
        this.plugin = plugin;
        this.positions = positions;
        this.spawnLocations = spawnLocations;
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
            EnemyKey target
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
        Runnable removeOnOwningRegion = () -> {
            try {
                entity.remove();
                removed.run();
            } catch (RuntimeException failure) {
                result.completeExceptionally(failure);
            }
        };
        try {
            // During disable the plugin cannot schedule new tasks. Remove immediately when
            // the caller already owns the entity; this also avoids a next-tick cleanup gap.
            if (Bukkit.isOwnedByCurrentRegion(entity)) {
                removeOnOwningRegion.run();
                return result.minimalCompletionStage();
            }
            boolean scheduled = entity.getScheduler().execute(
                    plugin, removeOnOwningRegion, retired, 1L);
            if (!scheduled) {
                retired.run();
            }
        } catch (RuntimeException failure) {
            result.completeExceptionally(failure);
        }
        return result.minimalCompletionStage();
    }

    /** Resolves the configured key directly and rejects non-living or non-spawnable entities. */
    private EntityType resolveEntityType(EnemyKey target) {
        for (EntityType type : EntityType.values()) {
            if (type != EntityType.UNKNOWN && type != EntityType.PLAYER
                    && type.isAlive() && type.isSpawnable()
                    && type.getKey().toString().equals(target.namespacedKey())) {
                return type;
            }
        }
        throw new IllegalArgumentException("No spawnable entity for encounter target: " + target);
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
                        () -> spawnAtPosition(session, spawn, world, type, point, attempts, result));
            } catch (RuntimeException schedulingFailure) {
                result.completeExceptionally(schedulingFailure);
            }
        });
    }

    private void spawnAtPosition(
            EncounterSession session,
            EncounterSpawn spawn,
            World world,
            EntityType type,
            EncounterCenter point,
            int attempts,
            CompletableFuture<UUID> result
    ) {
        try {
            Optional<Location> location = spawnLocations.resolve(world, point);
            if (location.isEmpty()) {
                findSpawnPosition(session, spawn, world, type, attempts - 1, result);
                return;
            }
            spawnEntity(session, world, type, location.orElseThrow(), result);
        } catch (RuntimeException failure) {
            result.completeExceptionally(failure);
        }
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
                spawned.setVisibleByDefault(false);
                assignSession(spawned, session);
            });

            if (!entity.isValid()) {
                throw new IllegalStateException("Encounter entity spawn was cancelled");
            }
            entities.put(entity.getUniqueId(), entity);
            showToOwner(entity, session);
            if (session.entityIds().isEmpty()) {
                log.debug("First enemy for encounter {} (session {}): {} in {} at {}, {}, {}; "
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
        data.set(encounterKey, PersistentDataType.STRING, session.encounterId().value());
        // Encounter entities are runtime state and must not survive a server restart.
        entity.setPersistent(false);
        if (entity instanceof Mob mob) {
            mob.setRemoveWhenFarAway(false);
            Player player = Bukkit.getPlayer(session.playerId());
            if (player != null && Bukkit.isOwnedByCurrentRegion(player)) {
                mob.setTarget(player);
            }
        }
    }

    /** Schedules visibility on the owner's scheduler; an unavailable owner fails spawning. */
    private void showToOwner(Entity entity, EncounterSession session) {
        Player player = Bukkit.getPlayer(session.playerId());
        UUID entityId = entity.getUniqueId();
        if (player == null || !player.getScheduler().execute(plugin,
                () -> {
                    // Cleanup can finish before the player's queued callback executes.
                    if (entities.get(entityId) == entity) {
                        player.showEntity(plugin, entity);
                    }
                }, null, 1L)) {
            throw new IllegalStateException("Encounter player is no longer available: "
                    + session.playerId());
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
                entities.remove(entity.getUniqueId(), entity);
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

    private static int checkedBlockCoordinate(double coordinate) {
        if (!Double.isFinite(coordinate) || coordinate < -30_000_000 || coordinate >= 30_000_000) {
            throw new IllegalArgumentException(
                    "Spawn coordinate outside world bounds: " + coordinate);
        }
        return (int) Math.floor(coordinate);
    }
}
