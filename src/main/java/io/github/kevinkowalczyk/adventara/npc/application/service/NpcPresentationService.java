package io.github.kevinkowalczyk.adventara.npc.application.service;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentation;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationStatus;
import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcPresentationPort;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcPresentationUseCase;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.shared.application.async.Futures;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.springframework.stereotype.Service;

/** Default asynchronous NPC presentation coordinator. */
@Service
public final class NpcPresentationService implements NpcPresentationUseCase {

    private final NpcDefinitionSource repository;
    private final NpcPresentationPort port;
    private final Object lifecycleLock = new Object();
    private final Map<NpcId, NpcLane> lanes = new HashMap<>();
    private boolean shutdownRequested;

    public NpcPresentationService(NpcDefinitionSource repository, NpcPresentationPort port) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.port = Objects.requireNonNull(port, "port");
    }

    @Override
    public CompletionStage<Map<NpcId, NpcPresentationResult>> initializeChunk(
            String worldName,
            int chunkX,
            int chunkZ
    ) {
        List<NpcPresentation> snapshot = snapshot(worldName, chunkX, chunkZ);
        Map<NpcId, CompletableFuture<NpcPresentationResult>> results = new TreeMap<>();
        List<NpcLane> toStart = new ArrayList<>();
        synchronized (lifecycleLock) {
            for (NpcPresentation presentation : snapshot) {
                if (shutdownRequested) {
                    results.put(presentation.id(), completed(NpcPresentationResult.failed(
                            "NPC presentation service is shutting down")));
                    continue;
                }
                NpcLane lane = lanes.computeIfAbsent(presentation.id(), NpcLane::new);
                EnqueuedOperation create = lane.enqueueCreate(presentation);

                results.put(presentation.id(), create.result());
                if (create.start()) {
                    toStart.add(lane);
                }
            }
        }
        startLanes(toStart);
        return collect(results);
    }

    @Override
    public CompletionStage<Map<NpcId, NpcPresentationResult>> removeChunk(
            String worldName,
            int chunkX,
            int chunkZ
    ) {
        List<NpcPresentation> snapshot = snapshot(worldName, chunkX, chunkZ);
        Map<NpcId, CompletableFuture<NpcPresentationResult>> results = new TreeMap<>();
        List<NpcLane> toStart = new ArrayList<>();
        synchronized (lifecycleLock) {
            for (NpcPresentation presentation : snapshot) {
                NpcLane lane = lanes.computeIfAbsent(presentation.id(), NpcLane::new);
                EnqueuedOperation removal = lane.enqueueRemove();
                results.put(presentation.id(), removal.result());
                if (removal.start()) {
                    toStart.add(lane);
                }
            }
        }
        startLanes(toStart);
        return collect(results);
    }

    @Override
    public CompletionStage<Map<NpcId, NpcPresentationResult>> shutdown() {
        // Stop new creations first; the port synchronizes on its own lanes, so this runs outside
        // the lifecycle lock.
        port.stopAccepting();
        Map<NpcId, CompletableFuture<NpcPresentationResult>> results = new TreeMap<>();
        List<NpcLane> toStart = new ArrayList<>();
        synchronized (lifecycleLock) {
            shutdownRequested = true;
            for (Map.Entry<NpcId, NpcLane> entry : new TreeMap<>(lanes).entrySet()) {
                EnqueuedOperation removal = entry.getValue().enqueueRemove();
                results.put(entry.getKey(), removal.result());
                if (removal.start()) {
                    toStart.add(entry.getValue());
                }
            }
        }
        startLanes(toStart);
        return collect(results);
    }

    /** Copies repository values before any asynchronous port operation can begin. */
    private List<NpcPresentation> snapshot(String worldName, int chunkX, int chunkZ) {
        List<NpcDefinition> definitions = repository.findByChunk(worldName, chunkX, chunkZ);
        if (definitions == null || definitions.isEmpty()) {
            return List.of();
        }
        Map<NpcId, NpcPresentation> presentations = new TreeMap<>();
        for (NpcDefinition definition : definitions) {
            NpcPresentation presentation = new NpcPresentation(
                    definition.id(),
                    definition.displayName(),
                    definition.world(),
                    definition.x(),
                    definition.y(),
                    definition.z(),
                    definition.yaw());
            presentations.putIfAbsent(presentation.id(), presentation);
        }
        return List.copyOf(presentations.values());
    }

    /** Starts lanes after the lifecycle and lane locks have been released. */
    private void startLanes(List<NpcLane> toStart) {
        for (NpcLane lane : toStart) {
            startNext(lane);
        }
    }

    /** Invokes the current operation without holding a lock. */
    private void startNext(NpcLane lane) {
        Operation operation = lane.currentOperation();
        if (operation == null) {
            return;
        }
        CompletionStage<NpcPresentationResult> stage;
        try {
            stage = operation.create
                    ? port.ensurePresent(operation.presentation)
                    : port.remove(operation.npcId);
        } catch (RuntimeException exception) {
            finish(lane, operation, NpcPresentationResult.failed(exception.toString()));
            return;
        }
        if (stage == null) {
            finish(lane, operation,
                    NpcPresentationResult.failed("Presentation port returned null"));
            return;
        }
        try {
            stage.whenComplete((result, error) -> finish(lane, operation,
                    error == null && result != null
                            ? result
                            : NpcPresentationResult.failed(error == null
                                    ? "Presentation port returned null result"
                                    : error.toString())));
        } catch (RuntimeException exception) {
            finish(lane, operation, NpcPresentationResult.failed(exception.toString()));
        }
    }

    /** Records an outcome, releases the lane, and only then notifies dependent callers. */
    private void finish(NpcLane lane, Operation operation, NpcPresentationResult result) {
        Operation next;
        synchronized (lane) {
            if (lane.queue.peekFirst() != operation) {
                return;
            }
            if (lane.pendingCreate == operation) {
                lane.pendingCreate = null;
            }
            lane.queue.removeFirst();
            next = lane.queue.peekFirst();
            if (next == null) {
                lane.running = false;
            }
        }
        operation.result.complete(result);
        if (next != null) {
            startNext(lane);
        }
    }

    /** Returns an immutable, id-sorted batch after every member has completed. */
    private CompletionStage<Map<NpcId, NpcPresentationResult>> collect(
            Map<NpcId, CompletableFuture<NpcPresentationResult>> results) {
        return Futures.allOf(results.values()).thenApply(ignored -> {
            Map<NpcId, NpcPresentationResult> completedResults = new TreeMap<>();
            results.forEach((id, result) -> completedResults.put(id, result.join()));
            return Collections.unmodifiableMap(completedResults);
        });
    }

    /** Creates a completed result future for a request rejected after shutdown. */
    private static CompletableFuture<NpcPresentationResult> completed(
            NpcPresentationResult result) {
        return CompletableFuture.completedFuture(result);
    }

    /** Holds one NPC's ordered requests and starts each only after its predecessor completes. */
    private final class NpcLane {
        private final NpcId npcId;
        private final ArrayDeque<Operation> queue = new ArrayDeque<>();
        private boolean running;
        private Operation pendingCreate;

        /** Creates a lane whose removals always target the same NPC. */
        private NpcLane(NpcId npcId) {
            this.npcId = npcId;
        }

        /** Coalesces only a create that is still the final queued request for this NPC. */
        private synchronized EnqueuedOperation enqueueCreate(NpcPresentation presentation) {
            if (pendingCreate != null && queue.peekLast() == pendingCreate) {
                return new EnqueuedOperation(pendingCreate.result, false);
            }
            Operation operation = new Operation(presentation.id(), presentation, true);
            pendingCreate = operation;
            queue.addLast(operation);
            boolean start = !running;
            if (start) {
                running = true;
            }
            return new EnqueuedOperation(operation.result, start);
        }

        /** Coalesces a trailing removal while preserving the NPC id for the port call. */
        private synchronized EnqueuedOperation enqueueRemove() {
            Operation last = queue.peekLast();
            if (last != null && !last.create) {
                return new EnqueuedOperation(last.result, false);
            }
            Operation operation = new Operation(npcId, null, false);
            queue.addLast(operation);
            boolean start = !running;
            if (start) {
                running = true;
            }
            return new EnqueuedOperation(operation.result, start);
        }

        /** Reads the next queued operation while leaving invocation to the caller. */
        private synchronized Operation currentOperation() {
            return queue.peekFirst();
        }
    }

    /** A single create or remove request and the future shared with its callers. */
    private static final class Operation {
        private final NpcId npcId;
        private final NpcPresentation presentation;
        private final boolean create;
        private final CompletableFuture<NpcPresentationResult> result = new CompletableFuture<>();

        /** Captures the target id and create payload for a queued port call. */
        private Operation(NpcId npcId, NpcPresentation presentation, boolean create) {
            this.npcId = npcId;
            this.presentation = presentation;
            this.create = create;
        }
    }

    private record EnqueuedOperation(
            CompletableFuture<NpcPresentationResult> result, boolean start) {}

}
