package io.github.kevinkowalczyk.adventara.npc.application.service;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationStatus;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.npc.application.port.NpcPresentationPort;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.application.port.NpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class NpcPresentationServiceTest {

    private static final String WORLD = "world";

    @Test
    void initializeChunk_CallsPortForEachRequestAndReturnsImmutableSortedResults() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("zeta"), npc("alpha"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> first = service.initializeChunk(
                WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.created());
        port.complete(1, NpcPresentationResult.created());
        Map<String, NpcPresentationResult> firstResults = first.toCompletableFuture().join();
        CompletionStage<Map<String, NpcPresentationResult>> repeatedStage = service.initializeChunk(
                WORLD, 0, 0);
        port.complete(2, NpcPresentationResult.alreadyPresent());
        port.complete(3, NpcPresentationResult.alreadyPresent());
        Map<String, NpcPresentationResult> repeated = repeatedStage.toCompletableFuture().join();

        // Assert
        assertThat(port.operations).extracting(operation -> operation.npcId)
                .containsExactly("alpha", "zeta", "alpha", "zeta");
        assertThat(firstResults.keySet()).containsExactly("alpha", "zeta");
        assertThat(firstResults.values()).extracting(NpcPresentationResult::status)
                .containsOnly(NpcPresentationStatus.CREATED);
        assertThat(repeated.get("alpha").status()).isEqualTo(NpcPresentationStatus.ALREADY_PRESENT);
        assertThatThrownBy(() -> firstResults.put("other", NpcPresentationResult.created()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void concurrentInitializations_SharePendingCreation() throws Exception {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        AtomicReference<CompletionStage<Map<String, NpcPresentationResult>>> first =
                new AtomicReference<>();
        AtomicReference<CompletionStage<Map<String, NpcPresentationResult>>> second =
                new AtomicReference<>();
        ConcurrentTestActions.runConcurrently(
                () -> first.set(service.initializeChunk(WORLD, 0, 0)),
                () -> second.set(service.initializeChunk(WORLD, 0, 0)));
        port.complete(0, NpcPresentationResult.created());

        // Assert
        assertThat(port.operations).hasSize(1);
        assertThat(first.get().toCompletableFuture().join())
                .isEqualTo(second.get().toCompletableFuture().join());
    }

    @Test
    void failedCreation_CanRetryAndOtherChunkEntriesStillComplete() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("bad"), npc("good"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> batch = service.initializeChunk(
                WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.failed("creation failed"));
        port.complete(1, NpcPresentationResult.created());
        Map<String, NpcPresentationResult> batchResults = batch.toCompletableFuture().join();
        CompletionStage<Map<String, NpcPresentationResult>> retry = service.initializeChunk(
                WORLD, 0, 0);
        port.complete(2, NpcPresentationResult.created());
        port.complete(3, NpcPresentationResult.alreadyPresent());

        // Assert
        assertThat(batchResults.get("bad").status()).isEqualTo(NpcPresentationStatus.FAILED);
        assertThat(batchResults.get("good").status()).isEqualTo(NpcPresentationStatus.CREATED);
        Map<String, NpcPresentationResult> retryResults = retry.toCompletableFuture().join();
        assertThat(retryResults.get("bad").status())
                .isEqualTo(NpcPresentationStatus.CREATED);
        assertThat(retryResults.get("good").status())
                .isEqualTo(NpcPresentationStatus.ALREADY_PRESENT);
        assertThat(port.operations).hasSize(4);
    }

    @Test
    void initializeChunk_UsesAnImmutablePresentationSnapshot() {
        // Arrange
        NpcDefinition definition = npc("one");
        FakeNpcSource repository = new FakeNpcSource(definition);
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> create = service.initializeChunk(
                WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.created());

        // Assert
        assertThat(port.operations.get(0).presentation)
                .isEqualTo(new NpcPresentation("one", "Display one", WORLD,
                        2.5, 64.0, 3.5, 90.0));
        assertThat(create.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.CREATED);
    }

    @Test
    void emptyRepository_DoesNotCallPortDuringInitializationRemovalOrShutdown() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource();
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        Map<String, NpcPresentationResult> initialized = service.initializeChunk(WORLD, 0, 0)
                .toCompletableFuture().join();
        Map<String, NpcPresentationResult> removed = service.removeChunk(WORLD, 0, 0)
                .toCompletableFuture().join();
        Map<String, NpcPresentationResult> shutdown = service.shutdown()
                .toCompletableFuture().join();

        // Assert
        assertThat(initialized).isEmpty();
        assertThat(removed).isEmpty();
        assertThat(shutdown).isEmpty();
        assertThat(port.operations).isEmpty();
    }

    @Test
    void initializeChunk_PropagatesWorldUnavailable() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> initialization =
                service.initializeChunk(WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.worldUnavailable());

        // Assert
        assertThat(initialization.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.WORLD_UNAVAILABLE);
    }

    @Test
    void removeDuringCreation_WaitsForCreationEvenWhenItFails() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> create = service.initializeChunk(
                WORLD, 0, 0);
        CompletionStage<Map<String, NpcPresentationResult>> remove = service.removeChunk(
                WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.failed("create failed"));

        // Assert before completing removal
        assertThat(port.operations).extracting(operation -> operation.kind)
                .containsExactly("create", "remove");
        assertThat(port.operations.get(1).npcId).isEqualTo("one");
        assertThat(remove.toCompletableFuture()).isNotDone();

        // Act
        port.complete(1, NpcPresentationResult.alreadyAbsent());

        // Assert
        assertThat(create.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.FAILED);
        assertThat(remove.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.ALREADY_ABSENT);
    }

    @Test
    void initializeDuringRemoval_QueuesCreationAfterRemoval() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> removal = service.removeChunk(
                WORLD, 0, 0);
        CompletionStage<Map<String, NpcPresentationResult>> creation = service.initializeChunk(
                WORLD, 0, 0);

        // Assert before completing removal
        assertThat(port.operations).extracting(operation -> operation.kind)
                .containsExactly("remove");
        assertThat(creation.toCompletableFuture()).isNotDone();

        // Act
        port.complete(0, NpcPresentationResult.alreadyAbsent());
        port.complete(1, NpcPresentationResult.created());

        // Assert
        assertThat(removal.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.ALREADY_ABSENT);
        assertThat(creation.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.CREATED);
        assertThat(port.operations).extracting(operation -> operation.kind)
                .containsExactly("remove", "create");
        assertThat(port.operations.get(0).npcId).isEqualTo("one");
    }

    @Test
    void loadUnloadLoadDuringCreation_PreservesFinalLoadedState() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> firstCreate = service.initializeChunk(
                WORLD, 0, 0);
        CompletionStage<Map<String, NpcPresentationResult>> removal = service.removeChunk(
                WORLD, 0, 0);
        CompletionStage<Map<String, NpcPresentationResult>> finalCreate = service.initializeChunk(
                WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.created());
        port.complete(1, NpcPresentationResult.removed());
        port.complete(2, NpcPresentationResult.created());

        // Assert
        assertThat(firstCreate.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.CREATED);
        assertThat(removal.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.REMOVED);
        assertThat(finalCreate.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.CREATED);
        assertThat(port.operations).extracting(operation -> operation.kind)
                .containsExactly("create", "remove", "create");
        assertThat(port.operations).extracting(operation -> operation.npcId)
                .containsExactly("one", "one", "one");
    }

    @Test
    void repeatedRemoveCallsSharePendingRemovalAndFailedRemovalCanRetry() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> first = service.removeChunk(
                WORLD, 0, 0);
        CompletionStage<Map<String, NpcPresentationResult>> duplicate = service.removeChunk(
                WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.failed("remove failed"));
        Map<String, NpcPresentationResult> firstResult = first.toCompletableFuture().join();
        CompletionStage<Map<String, NpcPresentationResult>> retry = service.removeChunk(
                WORLD, 0, 0);
        port.complete(1, NpcPresentationResult.removed());

        // Assert
        assertThat(port.operations).hasSize(2);
        assertThat(duplicate.toCompletableFuture().join()).isEqualTo(firstResult);
        assertThat(firstResult.get("one").status()).isEqualTo(NpcPresentationStatus.FAILED);
        assertThat(retry.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.REMOVED);
    }

    @Test
    void shutdown_WaitsForInFlightCreateThenRemovesAndRejectsLaterCreates() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> creation = service.initializeChunk(
                WORLD, 0, 0);
        CompletionStage<Map<String, NpcPresentationResult>> shutdown = service.shutdown();

        // Assert before completion
        assertThat(shutdown.toCompletableFuture()).isNotDone();
        assertThat(port.operations).extracting(operation -> operation.kind)
                .containsExactly("create");

        // Act
        port.complete(0, NpcPresentationResult.created());

        // Assert sequence and shutdown completion
        assertThat(port.operations).extracting(operation -> operation.kind)
                .containsExactly("create", "remove");
        assertThat(port.operations.get(1).npcId).isEqualTo("one");
        assertThat(shutdown.toCompletableFuture()).isNotDone();

        // Act
        port.complete(1, NpcPresentationResult.removed());
        CompletionStage<Map<String, NpcPresentationResult>> rejected = service.initializeChunk(
                WORLD, 0, 0);

        // Assert
        assertThat(creation.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.CREATED);
        assertThat(shutdown.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.REMOVED);
        assertThat(rejected.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.FAILED);
        assertThat(port.operations).hasSize(2);
    }

    @Test
    void shutdown_CanRetryAnUnsuccessfulRemoval() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);
        CompletionStage<Map<String, NpcPresentationResult>> creation = service.initializeChunk(
                WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.created());
        creation.toCompletableFuture().join();

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> firstShutdown = service.shutdown();
        port.complete(1, NpcPresentationResult.failed("remove failed"));
        CompletionStage<Map<String, NpcPresentationResult>> secondShutdown = service.shutdown();
        port.complete(2, NpcPresentationResult.removed());

        // Assert
        assertThat(firstShutdown.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.FAILED);
        assertThat(secondShutdown.toCompletableFuture().join().get("one").status())
                .isEqualTo(NpcPresentationStatus.REMOVED);
        assertThat(port.operations).extracting(operation -> operation.kind)
                .containsExactly("create", "remove", "remove");
        assertThat(port.operations).extracting(operation -> operation.npcId)
                .containsExactly("one", "one", "one");
    }

    @Test
    void exceptionalOrNullPortOutcomes_AreReportedAsFailed() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(
                npc("exception"), npc("null"), npc("throws"), npc("null-stage"));
        FakePresentationPort port = new FakePresentationPort();
        port.throwOnNpcId = "throws";
        port.nullStageNpcId = "null-stage";
        NpcPresentationService service = new NpcPresentationService(repository, port);

        // Act
        CompletionStage<Map<String, NpcPresentationResult>> batch = service.initializeChunk(
                WORLD, 0, 0);
        port.operations.get(0).future.completeExceptionally(new IllegalStateException("boom"));
        port.operations.get(1).future.complete(null);

        // Assert
        Map<String, NpcPresentationResult> results = batch.toCompletableFuture().join();
        assertThat(results.values()).extracting(NpcPresentationResult::status)
                .containsOnly(NpcPresentationStatus.FAILED);
        assertThat(results).hasSize(4);
    }

    @Test
    void shutdown_ShouldStopAcceptingBeforeQueueingAnyRemoval() {
        // Arrange
        FakeNpcSource repository = new FakeNpcSource(npc("one"), npc("two"));
        FakePresentationPort port = new FakePresentationPort();
        NpcPresentationService service = new NpcPresentationService(repository, port);
        service.initializeChunk(WORLD, 0, 0);
        port.complete(0, NpcPresentationResult.created());
        port.complete(1, NpcPresentationResult.created());

        // Act
        service.shutdown();

        // Assert
        assertThat(port.callOrder).containsExactly("stopAccepting", "remove:one", "remove:two");
    }

    private static NpcDefinition npc(String id) {
        return new NpcDefinition(id, "Display " + id, null, WORLD, 2.5, 64.0, 3.5, 90.0);
    }

    private static final class FakeNpcSource implements NpcDefinitionSource {
        private final List<NpcDefinition> definitions;

        private FakeNpcSource(NpcDefinition... definitions) {
            this.definitions = List.of(definitions);
        }

        @Override
        public Optional<NpcDefinition> find(String npcId) {
            return definitions.stream().filter(definition -> definition.id().equals(npcId))
                    .findFirst();
        }

        @Override
        public List<NpcDefinition> findByChunk(String worldName, int chunkX, int chunkZ) {
            return definitions;
        }

        @Override
        public List<NpcDefinition> all() {
            return definitions;
        }

    }

    private static final class FakePresentationPort implements NpcPresentationPort {
        private final List<PendingOperation> operations = Collections.synchronizedList(
                new ArrayList<>());
        private final List<String> callOrder = Collections.synchronizedList(new ArrayList<>());
        private String throwOnNpcId;
        private String nullStageNpcId;

        @Override
        public void stopAccepting() {
            callOrder.add("stopAccepting");
        }

        @Override
        public CompletionStage<NpcPresentationResult> ensurePresent(NpcPresentation presentation) {
            if (presentation.id().equals(throwOnNpcId)) {
                throw new IllegalStateException("port threw");
            }
            if (presentation.id().equals(nullStageNpcId)) {
                return null;
            }
            return add("create", presentation.id(), presentation);
        }

        @Override
        public CompletionStage<NpcPresentationResult> remove(String npcId) {
            callOrder.add("remove:" + npcId);
            return add("remove", npcId, null);
        }

        private CompletableFuture<NpcPresentationResult> add(
                String kind, String npcId, NpcPresentation presentation) {
            PendingOperation operation = new PendingOperation(kind, npcId, presentation);
            operations.add(operation);
            return operation.future;
        }

        private void complete(int index, NpcPresentationResult result) {
            operations.get(index).future.complete(result);
        }
    }

    private static final class PendingOperation {
        private final String kind;
        private final String npcId;
        private final NpcPresentation presentation;
        private final CompletableFuture<NpcPresentationResult> future = new CompletableFuture<>();

        private PendingOperation(String kind, String npcId, NpcPresentation presentation) {
            this.kind = kind;
            this.npcId = npcId;
            this.presentation = presentation;
        }
    }
}
