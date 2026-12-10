package io.github.kevinkowalczyk.adventara.npc.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentation;
import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcPresentationPort;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import io.github.kevinkowalczyk.adventara.npc.bukkit.NpcKeys;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import java.util.ArrayDeque;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bukkit and Folia adapter that owns the live entity handles for NPC presentations.
 * Only fully configured handles can yield an {@code ALREADY_PRESENT} result; failed setup remains a
 * cleanup-pending handle until removal or entity retirement confirms its absence.
 */
@org.springframework.stereotype.Component
public final class BukkitNpcPresentationAdapter implements NpcPresentationPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(BukkitNpcPresentationAdapter.class);

    private final JavaPlugin plugin;
    private final NamespacedKey npcIdKey;
    private final ConcurrentMap<String, TrackedNpc> entities = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Lane> lanes = new ConcurrentHashMap<>();
    private volatile boolean accepting = true;

    public BukkitNpcPresentationAdapter(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.npcIdKey = NpcKeys.npcId(plugin);
    }

    @Override
    public CompletionStage<NpcPresentationResult> ensurePresent(NpcPresentation presentation) {
        Objects.requireNonNull(presentation, "presentation");
        return enqueue(presentation.id().value(), new Request(presentation, true));
    }

    @Override
    public CompletionStage<NpcPresentationResult> remove(NpcId npcId) {
        Objects.requireNonNull(npcId, "npcId");
        return enqueue(npcId.value(), new Request(null, false));
    }

    /**
     * Stops accepting creation work and completes requests that have not started on a Bukkit
     * scheduler yet. The lifecycle owner should call this before queuing shutdown removals.
     */
    @Override
    public void stopAccepting() {
        accepting = false;
        for (var entry : lanes.entrySet()) {
            Lane lane = entry.getValue();
            ArrayDeque<Request> cancelled = new ArrayDeque<>();
            synchronized (lane) {
                Request active = lane.requests.peekFirst();
                if (active != null && active.phase == Phase.RUNNING) {
                    while (lane.requests.size() > 1) {
                        cancelled.addLast(lane.requests.removeLast());
                    }
                } else {
                    while (!lane.requests.isEmpty()) {
                        cancelled.addLast(lane.requests.removeFirst());
                    }
                    lane.running = false;
                }
            }
            for (Request request : cancelled) {
                request.result.complete(NpcPresentationResult.failed(
                        "NPC presentation adapter is shutting down"));
            }
        }
    }

    private CompletionStage<NpcPresentationResult> enqueue(String npcId, Request request) {
        Lane lane = lanes.computeIfAbsent(npcId, ignored -> new Lane());
        Request requestToStart = null;
        synchronized (lane) {
            if (!accepting && request.ensure) {
                request.result.complete(NpcPresentationResult.failed(
                        "NPC presentation adapter is shutting down"));
                return request.result.minimalCompletionStage();
            }
            Request equivalent = lane.find(request.ensure);
            if (equivalent != null) {
                return equivalent.result.minimalCompletionStage();
            }
            lane.requests.addLast(request);
            if (!lane.running) {
                lane.running = true;
                requestToStart = request;
            }
        }
        if (requestToStart != null) {
            start(npcId, lane, requestToStart);
        }
        return request.result.minimalCompletionStage();
    }

    private void start(String npcId, Lane lane, Request request) {
        request.result.whenComplete((result, error) -> finish(npcId, lane, request));
        try {
            if (request.ensure) {
                startEnsure(npcId, lane, request, request.presentation);
            } else {
                runRequest(npcId, lane, request, () -> startRemove(npcId, lane, request));
            }
        } catch (RuntimeException failure) {
            LOGGER.error("Could not schedule NPC presentation operation for {}", npcId, failure);
            request.result.complete(NpcPresentationResult.failed(failureDetail(failure)));
        }
    }

    private void startEnsure(
            String npcId,
            Lane lane,
            Request request,
            NpcPresentation presentation) {
        CompletableFuture<NpcPresentationResult> result = request.result;
        World world = Bukkit.getWorld(presentation.world());
        if (world == null) {
            result.complete(NpcPresentationResult.worldUnavailable());
            return;
        }

        int chunkX = floorToChunk(presentation.x());
        int chunkZ = floorToChunk(presentation.z());
        Runnable createOrAdopt = () -> runRequest(npcId, lane, request,
                () -> ensureInRegion(npcId, lane, request, presentation, world, chunkX, chunkZ));
        if (Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ)) {
            createOrAdopt.run();
            return;
        }

        scheduleRegionTask(npcId, lane, request, world, chunkX, chunkZ, createOrAdopt);
    }

    /** Creates or adopts a villager only while its loaded chunk belongs to this region. */
    private void ensureInRegion(
            String npcId,
            Lane lane,
            Request request,
            NpcPresentation presentation,
            World world,
            int chunkX,
            int chunkZ) {
        CompletableFuture<NpcPresentationResult> result = request.result;
        if (!plugin.isEnabled()) {
            result.complete(NpcPresentationResult.failed("Plugin is shutting down"));
            return;
        }
        if (!Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ)) {
            result.complete(NpcPresentationResult.failed(
                    "NPC region scheduler lost region ownership"));
            return;
        }
        if (!world.isChunkLoaded(chunkX, chunkZ)) {
            result.complete(NpcPresentationResult.failed(
                    "NPC chunk is not loaded; retry on chunk load"));
            return;
        }

        TrackedNpc trackedNpc = entities.get(npcId);
        Entity tracked = trackedNpc == null ? null : trackedNpc.entity();
        if (tracked != null) {
            if (Bukkit.isOwnedByCurrentRegion(tracked)) {
                if (tracked.isValid()) {
                    result.complete(trackedNpc.ready()
                            ? NpcPresentationResult.alreadyPresent()
                            : NpcPresentationResult.failed(
                                    "NPC cleanup is pending after failed presentation setup"));
                    return;
                }
                entities.remove(npcId, trackedNpc);
            } else {
                checkTrackedEntity(
                        npcId, lane, request, trackedNpc, presentation, world, chunkX, chunkZ);
                return;
            }
        }

        Chunk chunk = world.getChunkAt(chunkX, chunkZ);
        Entity existing = findMarkedEntity(chunk, npcId);
        if (existing != null) {
            if (!(existing instanceof Villager villager)) {
                entities.put(npcId, new TrackedNpc(existing, false));
                result.complete(NpcPresentationResult.failed(
                        "Marked NPC " + npcId + " is not a villager"));
                return;
            }
            try {
                configure(villager, presentation);
                entities.put(npcId, new TrackedNpc(existing, true));
                result.complete(NpcPresentationResult.alreadyPresent());
            } catch (RuntimeException failure) {
                entities.put(npcId, new TrackedNpc(existing, false));
                LOGGER.error("Could not configure existing NPC {}", npcId, failure);
                result.complete(NpcPresentationResult.failed(failureDetail(failure)));
            }
            return;
        }

        Location location = new Location(
                world,
                presentation.x(),
                presentation.y(),
                presentation.z(),
                (float) presentation.yaw(),
                0.0f);
        AtomicReference<Entity> spawned = new AtomicReference<>();
        Consumer<Villager> setup = villager -> {
            spawned.set(villager);
            configure(villager, presentation);
            villager.getPersistentDataContainer().set(npcIdKey, PersistentDataType.STRING, npcId);
        };
        try {
            Villager entity = world.spawn(location, Villager.class, setup);
            if (entity == null || !entity.isValid()) {
                throw new IllegalStateException("NPC spawn did not produce a live villager");
            }
            entities.put(npcId, new TrackedNpc(entity, true));
            result.complete(NpcPresentationResult.created());
        } catch (RuntimeException failure) {
            LOGGER.error("Could not spawn NPC {}", npcId, failure);
            rollbackSpawn(npcId, spawned.get(), result, failure);
        }
    }

    /** Checks a moved entity on its own scheduler before deciding whether to recreate it. */
    private void checkTrackedEntity(
            String npcId,
            Lane lane,
            Request request,
            TrackedNpc trackedNpc,
            NpcPresentation presentation,
            World world,
            int chunkX,
            int chunkZ) {
        Entity tracked = trackedNpc.entity();
        Runnable inspect = () -> runRequest(npcId, lane, request, () -> {
                if (tracked.isValid()) {
                    request.result.complete(trackedNpc.ready()
                            ? NpcPresentationResult.alreadyPresent()
                            : NpcPresentationResult.failed(
                                    "NPC cleanup is pending after failed presentation setup"));
                    return;
                }
                entities.remove(npcId, trackedNpc);
                if (queueAgain(npcId, lane, request)) {
                    scheduleEnsureInRegion(
                            npcId, lane, request, presentation, world, chunkX, chunkZ);
                }
            });
        Runnable retired = () -> completeOffScheduler(request, () -> {
            try {
                entities.remove(npcId, trackedNpc);
                if (queueAgain(npcId, lane, request)) {
                    scheduleEnsureInRegion(
                            npcId, lane, request, presentation, world, chunkX, chunkZ);
                }
            } catch (RuntimeException failure) {
                LOGGER.error("Could not resume ensure for retired NPC {}", npcId, failure);
                request.result.complete(NpcPresentationResult.failed(failureDetail(failure)));
            }
        });
        if (!queueAgain(npcId, lane, request)) {
            return;
        }
        boolean scheduled = tracked.getScheduler().execute(plugin, inspect, retired, 1L);
        if (!scheduled) {
            entities.remove(npcId, trackedNpc);
            scheduleEnsureInRegion(npcId, lane, request, presentation, world, chunkX, chunkZ);
        }
    }

    private void scheduleEnsureInRegion(
            String npcId,
            Lane lane,
            Request request,
            NpcPresentation presentation,
            World world,
            int chunkX,
            int chunkZ) {
        Runnable task = () -> runRequest(npcId, lane, request,
                () -> ensureInRegion(npcId, lane, request, presentation, world, chunkX, chunkZ));
        scheduleRegionTask(npcId, lane, request, world, chunkX, chunkZ, task);
    }

    /** Removes partial creation, retaining an unsuccessful cleanup handle if removal fails. */
    private void rollbackSpawn(
            String npcId,
            Entity entity,
            CompletableFuture<NpcPresentationResult> result,
            RuntimeException spawnFailure) {
        if (entity == null) {
            result.complete(NpcPresentationResult.failed(failureDetail(spawnFailure)));
            return;
        }
        TrackedNpc cleanupHandle = new TrackedNpc(entity, false);
        entities.put(npcId, cleanupHandle);
        try {
            entity.remove();
            entities.remove(npcId, cleanupHandle);
            result.complete(NpcPresentationResult.failed(failureDetail(spawnFailure)));
        } catch (RuntimeException rollbackFailure) {
            LOGGER.error(
                    "Could not roll back partially spawned NPC {}; retaining its cleanup handle",
                    npcId,
                    rollbackFailure);
            result.complete(NpcPresentationResult.failed(
                    failureDetail(spawnFailure)
                            + "; rollback failed: " + failureDetail(rollbackFailure)));
        }
    }

    private void startRemove(String npcId, Lane lane, Request request) {
        CompletableFuture<NpcPresentationResult> result = request.result;
        TrackedNpc trackedNpc = entities.get(npcId);
        if (trackedNpc == null) {
            result.complete(NpcPresentationResult.alreadyAbsent());
            return;
        }
        Entity entity = trackedNpc.entity();

        Runnable removeOnOwner = () -> runRequest(npcId, lane, request,
                () -> removeOnOwner(npcId, trackedNpc, result));
        Runnable retired = () -> completeOffScheduler(request, () -> {
            entities.remove(npcId, trackedNpc);
            result.complete(NpcPresentationResult.alreadyAbsent());
        });
        if (Bukkit.isOwnedByCurrentRegion(entity)) {
            removeOnOwner(npcId, trackedNpc, result);
            return;
        }
        if (!accepting || !plugin.isEnabled()) {
            result.complete(NpcPresentationResult.failed(
                    "Cannot schedule cross-region NPC removal while the plugin is shutting down"));
            return;
        }
        if (!queueAgain(npcId, lane, request)) {
            return;
        }
        EntityScheduler scheduler = entity.getScheduler();
        boolean scheduled = scheduler.execute(plugin, removeOnOwner, retired, 1L);
        if (!scheduled) {
            entities.remove(npcId, trackedNpc);
            result.complete(NpcPresentationResult.alreadyAbsent());
        }
    }

    private void removeOnOwner(
            String npcId,
            TrackedNpc trackedNpc,
            CompletableFuture<NpcPresentationResult> result) {
        Entity entity = trackedNpc.entity();
        if (!Bukkit.isOwnedByCurrentRegion(entity)) {
            result.complete(NpcPresentationResult.failed("Entity scheduler lost entity ownership"));
            return;
        }
        if (!entity.isValid()) {
            entities.remove(npcId, trackedNpc);
            result.complete(NpcPresentationResult.alreadyAbsent());
            return;
        }
        try {
            entity.remove();
            entities.remove(npcId, trackedNpc);
            result.complete(NpcPresentationResult.removed());
        } catch (RuntimeException failure) {
            LOGGER.error("Could not remove NPC {}", npcId, failure);
            result.complete(NpcPresentationResult.failed(failureDetail(failure)));
        }
    }

    private Entity findMarkedEntity(Chunk chunk, String npcId) {
        for (Entity entity : chunk.getEntities()) {
            String markedId = entity.getPersistentDataContainer().get(
                    npcIdKey, PersistentDataType.STRING);
            if (npcId.equals(markedId)) {
                return entity;
            }
        }
        return null;
    }

    private static void configure(Villager villager, NpcPresentation presentation) {
        villager.setInvulnerable(true);
        villager.customName(Component.text(presentation.name()));
        villager.setCustomNameVisible(true);
        villager.setRotation((float) presentation.yaw(), villager.getLocation().getPitch());
        villager.setAI(false);
        // A saved legacy entity can persist until this chunk is next saved; avoid future orphans.
        villager.setPersistent(false);
    }

    private void finish(
            String npcId,
            Lane lane,
            Request request) {
        Request next;
        synchronized (lane) {
            if (lane.requests.peekFirst() != request) {
                return;
            }
            request.phase = Phase.DONE;
            lane.requests.removeFirst();
            next = lane.requests.peekFirst();
            if (next == null) {
                lane.running = false;
            }
        }
        if (next != null) {
            start(npcId, lane, next);
        }
    }

    private void runRequest(String npcId, Lane lane, Request request, Runnable operation) {
        if (!beginRequest(npcId, lane, request)) {
            return;
        }
        try {
            operation.run();
        } catch (RuntimeException failure) {
            LOGGER.error("Could not run NPC presentation operation for {}", npcId, failure);
            request.result.complete(NpcPresentationResult.failed(failureDetail(failure)));
        }
    }

    /** Marks actual owner-context execution so shutdown can cancel only unstarted work. */
    private boolean beginRequest(String npcId, Lane lane, Request request) {
        boolean allowedAfterShutdown = false;
        if (!accepting && !request.ensure) {
            TrackedNpc trackedNpc = entities.get(npcId);
            allowedAfterShutdown = trackedNpc == null
                    || Bukkit.isOwnedByCurrentRegion(trackedNpc.entity());
        }
        boolean reject;
        synchronized (lane) {
            if (lane.requests.peekFirst() != request || request.result.isDone()) {
                return false;
            }
            reject = !accepting && !allowedAfterShutdown;
            if (!reject) {
                request.phase = Phase.RUNNING;
            }
        }
        if (reject) {
            request.result.complete(NpcPresentationResult.failed(
                    "NPC presentation adapter is shutting down"));
            return false;
        }
        return true;
    }

    /** Marks a context handoff as queued so cancelled scheduler work can be settled on shutdown. */
    private boolean queueAgain(String npcId, Lane lane, Request request) {
        boolean reject;
        synchronized (lane) {
            if (lane.requests.peekFirst() != request || request.result.isDone()) {
                return false;
            }
            reject = !accepting;
            if (!reject) {
                request.phase = Phase.QUEUED;
            }
        }
        if (reject) {
            request.result.complete(NpcPresentationResult.failed(
                    "NPC presentation adapter is shutting down"));
            return false;
        }
        return true;
    }

    private void scheduleRegionTask(
            String npcId,
            Lane lane,
            Request request,
            World world,
            int chunkX,
            int chunkZ,
            Runnable task) {
        try {
            if (Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ)) {
                task.run();
                return;
            }
            if (!accepting || !plugin.isEnabled()) {
                request.result.complete(NpcPresentationResult.failed(
                        "Cannot schedule NPC creation while the plugin is shutting down"));
                return;
            }
            Bukkit.getRegionScheduler().execute(plugin, world, chunkX, chunkZ, task);
        } catch (RuntimeException failure) {
            LOGGER.error("Could not schedule NPC {} in its owning region", npcId, failure);
            request.result.complete(NpcPresentationResult.failed(failureDetail(failure)));
        }
    }

    private static void completeOffScheduler(Request request, Runnable completion) {
        try {
            CompletableFuture.runAsync(() -> {
                try {
                    completion.run();
                } catch (RuntimeException failure) {
                    LOGGER.error("Could not finish NPC operation after entity retirement", failure);
                    request.result.complete(NpcPresentationResult.failed(failureDetail(failure)));
                }
            });
        } catch (RuntimeException failure) {
            LOGGER.error("Could not hand off NPC retirement bookkeeping", failure);
            request.result.complete(NpcPresentationResult.failed(failureDetail(failure)));
        }
    }

    private static int floorToChunk(double coordinate) {
        return Math.floorDiv((int) Math.floor(coordinate), 16);
    }

    private static String failureDetail(RuntimeException failure) {
        String message = failure.getMessage();
        return message == null ? failure.getClass().getSimpleName() : message;
    }

    private static final class Lane {
        private final ArrayDeque<Request> requests = new ArrayDeque<>();
        private boolean running;

        private Request find(boolean ensure) {
            Request last = requests.peekLast();
            if (last != null && last.ensure == ensure) {
                return last;
            }
            return null;
        }
    }

    private enum Phase {
        QUEUED,
        RUNNING,
        DONE
    }

    /** A false-ready handle is retained for cleanup but cannot produce ALREADY_PRESENT. */
    private record TrackedNpc(Entity entity, boolean ready) {}

    private static final class Request {
        private final NpcPresentation presentation;
        private final boolean ensure;
        private final CompletableFuture<NpcPresentationResult> result = new CompletableFuture<>();
        private Phase phase = Phase.QUEUED;

        private Request(NpcPresentation presentation, boolean ensure) {
            this.presentation = presentation;
            this.ensure = ensure;
        }
    }
}
