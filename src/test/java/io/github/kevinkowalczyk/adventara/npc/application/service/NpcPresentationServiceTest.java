package io.github.kevinkowalczyk.adventara.npc.application.service;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationStatus;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcPresentationPort;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class NpcPresentationServiceTest {

    private static final String WORLD = "world";

    @Nested
    class InitializeChunk {

        @Test
        void callsPortForEachRequestAndReturnsImmutableSortedResults() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("zeta"), npc("alpha"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> first = service.initializeChunk(
                    WORLD, 0, 0);
            port.complete(0, NpcPresentationResult.created());
            port.complete(1, NpcPresentationResult.created());
            Map<NpcId, NpcPresentationResult> firstResults = first.toCompletableFuture().join();
            CompletionStage<Map<NpcId, NpcPresentationResult>> repeatedStage = service.initializeChunk(
                    WORLD, 0, 0);
            port.complete(2, NpcPresentationResult.alreadyPresent());
            port.complete(3, NpcPresentationResult.alreadyPresent());
            Map<NpcId, NpcPresentationResult> repeated = repeatedStage.toCompletableFuture().join();

            // Assert
            assertThat(port.operations).extracting(operation -> operation.npcId)
                    .containsExactly(NpcId.of("alpha"), NpcId.of("zeta"), NpcId.of("alpha"), NpcId.of("zeta"));
            assertThat(firstResults.keySet()).containsExactly(NpcId.of("alpha"), NpcId.of("zeta"));
            assertThat(firstResults.values()).extracting(NpcPresentationResult::status)
                    .containsOnly(NpcPresentationStatus.CREATED);
            assertThat(repeated.get(NpcId.of("alpha")).status()).isEqualTo(NpcPresentationStatus.ALREADY_PRESENT);
            assertThatThrownBy(() -> firstResults.put(NpcId.of("other"), NpcPresentationResult.created()))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void sharePendingCreationWhenConcurrent() throws Exception {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("one"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            AtomicReference<CompletionStage<Map<NpcId, NpcPresentationResult>>> first =
                    new AtomicReference<>();
            AtomicReference<CompletionStage<Map<NpcId, NpcPresentationResult>>> second =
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
        void failedCreationCanRetryAndOtherChunkEntriesStillComplete() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("bad"), npc("good"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> batch = service.initializeChunk(
                    WORLD, 0, 0);
            port.complete(0, NpcPresentationResult.failed("creation failed"));
            port.complete(1, NpcPresentationResult.created());
            Map<NpcId, NpcPresentationResult> batchResults = batch.toCompletableFuture().join();
            CompletionStage<Map<NpcId, NpcPresentationResult>> retry = service.initializeChunk(
                    WORLD, 0, 0);
            port.complete(2, NpcPresentationResult.created());
            port.complete(3, NpcPresentationResult.alreadyPresent());
            Map<NpcId, NpcPresentationResult> retryResults = retry.toCompletableFuture().join();

            // Assert
            assertThat(batchResults.get(NpcId.of("bad")).status()).isEqualTo(NpcPresentationStatus.FAILED);
            assertThat(batchResults.get(NpcId.of("good")).status()).isEqualTo(NpcPresentationStatus.CREATED);
            assertThat(retryResults.get(NpcId.of("bad")).status())
                    .isEqualTo(NpcPresentationStatus.CREATED);
            assertThat(retryResults.get(NpcId.of("good")).status())
                    .isEqualTo(NpcPresentationStatus.ALREADY_PRESENT);
            assertThat(port.operations).hasSize(4);
        }

        @Test
        void usesAnImmutablePresentationSnapshot() {
            // Arrange
            NpcDefinition definition = npc("one");
            FakeNpcSource repository = new FakeNpcSource(definition);
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> create = service.initializeChunk(
                    WORLD, 0, 0);
            port.complete(0, NpcPresentationResult.created());

            // Assert
            assertThat(port.operations.get(0).presentation)
                    .isEqualTo(new NpcPresentation(NpcId.of("one"), "Display one", WORLD,
                            2.5, 64.0, 3.5, 90.0));
            assertThat(create.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.CREATED);
        }

        @Test
        void propagatesWorldUnavailable() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("one"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> initialization =
                    service.initializeChunk(WORLD, 0, 0);
            port.complete(0, NpcPresentationResult.worldUnavailable());

            // Assert
            assertThat(initialization.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.WORLD_UNAVAILABLE);
        }
    }

    @Nested
    class RemoveChunk {

        @Test
        void sharePendingRemovalAndFailedRemovalCanRetry() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("one"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> first = service.removeChunk(
                    WORLD, 0, 0);
            CompletionStage<Map<NpcId, NpcPresentationResult>> duplicate = service.removeChunk(
                    WORLD, 0, 0);
            port.complete(0, NpcPresentationResult.failed("remove failed"));
            Map<NpcId, NpcPresentationResult> firstResult = first.toCompletableFuture().join();
            CompletionStage<Map<NpcId, NpcPresentationResult>> retry = service.removeChunk(
                    WORLD, 0, 0);
            port.complete(1, NpcPresentationResult.removed());

            // Assert
            assertThat(port.operations).hasSize(2);
            assertThat(duplicate.toCompletableFuture().join()).isEqualTo(firstResult);
            assertThat(firstResult.get(NpcId.of("one")).status()).isEqualTo(NpcPresentationStatus.FAILED);
            assertThat(retry.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.REMOVED);
        }
    }

    @Nested
    class Ordering {

        @Test
        void removeDuringCreationWaitsForCreationEvenWhenItFails() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("one"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> create = service.initializeChunk(
                    WORLD, 0, 0);
            CompletionStage<Map<NpcId, NpcPresentationResult>> remove = service.removeChunk(
                    WORLD, 0, 0);
            port.complete(0, NpcPresentationResult.failed("create failed"));

            // Assert before completing removal
            assertThat(port.operations).extracting(operation -> operation.kind)
                    .containsExactly("create", "remove");
            assertThat(port.operations.get(1).npcId).isEqualTo(NpcId.of("one"));
            assertThat(remove.toCompletableFuture()).isNotDone();

            // Act
            port.complete(1, NpcPresentationResult.alreadyAbsent());

            // Assert
            assertThat(create.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.FAILED);
            assertThat(remove.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.ALREADY_ABSENT);
        }

        @Test
        void initializeDuringRemovalQueuesCreationAfterRemoval() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("one"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> removal = service.removeChunk(
                    WORLD, 0, 0);
            CompletionStage<Map<NpcId, NpcPresentationResult>> creation = service.initializeChunk(
                    WORLD, 0, 0);

            // Assert before completing removal
            assertThat(port.operations).extracting(operation -> operation.kind)
                    .containsExactly("remove");
            assertThat(creation.toCompletableFuture()).isNotDone();

            // Act
            port.complete(0, NpcPresentationResult.alreadyAbsent());
            port.complete(1, NpcPresentationResult.created());

            // Assert
            assertThat(removal.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.ALREADY_ABSENT);
            assertThat(creation.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.CREATED);
            assertThat(port.operations).extracting(operation -> operation.kind)
                    .containsExactly("remove", "create");
            assertThat(port.operations.get(0).npcId).isEqualTo(NpcId.of("one"));
        }

        @Test
        void preservesFinalLoadedStateAcrossLoadUnloadLoadDuringCreation() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("one"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> firstCreate = service.initializeChunk(
                    WORLD, 0, 0);
            CompletionStage<Map<NpcId, NpcPresentationResult>> removal = service.removeChunk(
                    WORLD, 0, 0);
            CompletionStage<Map<NpcId, NpcPresentationResult>> finalCreate = service.initializeChunk(
                    WORLD, 0, 0);
            port.complete(0, NpcPresentationResult.created());
            port.complete(1, NpcPresentationResult.removed());
            port.complete(2, NpcPresentationResult.created());

            // Assert
            assertThat(firstCreate.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.CREATED);
            assertThat(removal.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.REMOVED);
            assertThat(finalCreate.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.CREATED);
            assertThat(port.operations).extracting(operation -> operation.kind)
                    .containsExactly("create", "remove", "create");
            assertThat(port.operations).extracting(operation -> operation.npcId)
                    .containsExactly(NpcId.of("one"), NpcId.of("one"), NpcId.of("one"));
        }
    }

    @Nested
    class Shutdown {

        @Test
        void waitsForInFlightCreateThenRemovesAndRejectsLaterCreates() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("one"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> creation = service.initializeChunk(
                    WORLD, 0, 0);
            CompletionStage<Map<NpcId, NpcPresentationResult>> shutdown = service.shutdown();

            // Assert before completion
            assertThat(shutdown.toCompletableFuture()).isNotDone();
            assertThat(port.operations).extracting(operation -> operation.kind)
                    .containsExactly("create");

            // Act
            port.complete(0, NpcPresentationResult.created());

            // Assert sequence and shutdown completion
            assertThat(port.operations).extracting(operation -> operation.kind)
                    .containsExactly("create", "remove");
            assertThat(port.operations.get(1).npcId).isEqualTo(NpcId.of("one"));
            assertThat(shutdown.toCompletableFuture()).isNotDone();

            // Act
            port.complete(1, NpcPresentationResult.removed());
            CompletionStage<Map<NpcId, NpcPresentationResult>> rejected = service.initializeChunk(
                    WORLD, 0, 0);

            // Assert
            assertThat(creation.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.CREATED);
            assertThat(shutdown.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.REMOVED);
            assertThat(rejected.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.FAILED);
            assertThat(port.operations).hasSize(2);
        }

        @Test
        void canRetryAnUnsuccessfulRemoval() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(npc("one"));
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);
            CompletionStage<Map<NpcId, NpcPresentationResult>> creation = service.initializeChunk(
                    WORLD, 0, 0);
            port.complete(0, NpcPresentationResult.created());
            creation.toCompletableFuture().join();

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> firstShutdown = service.shutdown();
            port.complete(1, NpcPresentationResult.failed("remove failed"));
            CompletionStage<Map<NpcId, NpcPresentationResult>> secondShutdown = service.shutdown();
            port.complete(2, NpcPresentationResult.removed());

            // Assert
            assertThat(firstShutdown.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.FAILED);
            assertThat(secondShutdown.toCompletableFuture().join().get(NpcId.of("one")).status())
                    .isEqualTo(NpcPresentationStatus.REMOVED);
            assertThat(port.operations).extracting(operation -> operation.kind)
                    .containsExactly("create", "remove", "remove");
            assertThat(port.operations).extracting(operation -> operation.npcId)
                    .containsExactly(NpcId.of("one"), NpcId.of("one"), NpcId.of("one"));
        }

        @Test
        void stopsAcceptingBeforeQueueingAnyRemoval() {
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
    }

    @Nested
    class EmptyRepository {

        @Test
        void doesNotCallPortDuringInitializationRemovalOrShutdown() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource();
            FakePresentationPort port = new FakePresentationPort();
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            Map<NpcId, NpcPresentationResult> initialized = service.initializeChunk(WORLD, 0, 0)
                    .toCompletableFuture().join();
            Map<NpcId, NpcPresentationResult> removed = service.removeChunk(WORLD, 0, 0)
                    .toCompletableFuture().join();
            Map<NpcId, NpcPresentationResult> shutdown = service.shutdown()
                    .toCompletableFuture().join();

            // Assert
            assertThat(initialized).isEmpty();
            assertThat(removed).isEmpty();
            assertThat(shutdown).isEmpty();
            assertThat(port.operations).isEmpty();
        }
    }

    @Nested
    class PortOutcomes {

        @Test
        void exceptionalOrNullOutcomesAreReportedAsFailed() {
            // Arrange
            FakeNpcSource repository = new FakeNpcSource(
                    npc("exception"), npc("null"), npc("throws"), npc("null-stage"));
            FakePresentationPort port = new FakePresentationPort();
            port.throwOnNpcId = NpcId.of("throws");
            port.nullStageNpcId = NpcId.of("null-stage");
            NpcPresentationService service = new NpcPresentationService(repository, port);

            // Act
            CompletionStage<Map<NpcId, NpcPresentationResult>> batch = service.initializeChunk(
                    WORLD, 0, 0);
            port.operations.get(0).future.completeExceptionally(new IllegalStateException("boom"));
            port.operations.get(1).future.complete(null);
            Map<NpcId, NpcPresentationResult> results = batch.toCompletableFuture().join();

            // Assert
            assertThat(results.values()).extracting(NpcPresentationResult::status)
                    .containsOnly(NpcPresentationStatus.FAILED);
            assertThat(results).hasSize(4);
        }
    }

    private static NpcDefinition npc(String id) {
        return new NpcDefinition(NpcId.of(id), "Display " + id, null, WORLD, 2.5, 64.0, 3.5, 90.0);
    }

    private static final class FakeNpcSource implements NpcDefinitionSource {
        private final List<NpcDefinition> definitions;

        private FakeNpcSource(NpcDefinition... definitions) {
            this.definitions = List.of(definitions);
        }

        @Override
        public Optional<NpcDefinition> find(NpcId npcId) {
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
        private NpcId throwOnNpcId;
        private NpcId nullStageNpcId;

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
        public CompletionStage<NpcPresentationResult> remove(NpcId npcId) {
            callOrder.add("remove:" + npcId.value());
            return add("remove", npcId, null);
        }

        private CompletableFuture<NpcPresentationResult> add(
                String kind, NpcId npcId, NpcPresentation presentation) {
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
        private final NpcId npcId;
        private final NpcPresentation presentation;
        private final CompletableFuture<NpcPresentationResult> future = new CompletableFuture<>();

        private PendingOperation(String kind, NpcId npcId, NpcPresentation presentation) {
            this.kind = kind;
            this.npcId = npcId;
            this.presentation = presentation;
        }
    }
}
