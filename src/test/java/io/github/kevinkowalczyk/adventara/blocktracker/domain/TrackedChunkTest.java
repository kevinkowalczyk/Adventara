package io.github.kevinkowalczyk.adventara.blocktracker.domain;

import io.github.kevinkowalczyk.adventara.blocktracker.domain.TrackedChunk.LoadState;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.NATURAL;
import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.PLACED;
import static io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus.UNKNOWN;
import static org.assertj.core.api.Assertions.assertThat;

class TrackedChunkTest {

    private final AtomicLong generations = new AtomicLong();
    private final TrackedChunk chunk = new TrackedChunk(generations::incrementAndGet);

    @Nested
    class NewChunk {

        @Test
        void startsUnloadedUnknownAndAwaitingItsFirstLoad() {
            // Assert
            assertThat(chunk.loadState()).isEqualTo(LoadState.UNLOADED);
            assertThat(chunk.needsLoad()).isTrue();
            assertThat(chunk.statusOf(42)).isEqualTo(UNKNOWN);
            assertThat(chunk.isDirty()).isFalse();
            assertThat(chunk.isUnused()).isFalse();
        }
    }

    @Nested
    class CompleteLoad {

        @Test
        void appliesTheLastLocalChangeToEachBlock() {
            // Arrange
            long load = chunk.startLoad();
            chunk.remove(10);
            chunk.add(10);
            chunk.add(20);
            chunk.remove(20);
            chunk.add(42);

            // Act
            boolean accepted = chunk.completeLoad(load, set(10, 20, 30));

            // Assert
            assertThat(accepted).isTrue();
            assertThat(chunk.blocks()).containsExactlyInAnyOrder(10, 30, 42);
            assertThat(chunk.loadState()).isEqualTo(LoadState.READY);
        }

        @Test
        void cachesAnEmptyResultWithoutDirtyingTheChunk() {
            // Act
            chunk.completeLoad(chunk.startLoad(), set());

            // Assert
            assertThat(chunk.statusOf(42)).isEqualTo(NATURAL);
            assertThat(chunk.needsLoad()).as("empty loaded chunks need no repeat query").isFalse();
            assertThat(chunk.isDirty()).isFalse();
        }
    }

    @Nested
    class NeedsSave {

        @Test
        void isFalseWhileTheBaseIsIncomplete() {
            // Arrange
            long load = chunk.startLoad();
            chunk.add(99);

            // Assert
            assertThat(chunk.isDirty()).isTrue();
            assertThat(chunk.needsSave()).as("partial data must never overwrite the database").isFalse();

            // Act
            chunk.completeLoad(load, set(42));

            // Assert
            assertThat(chunk.needsSave()).isTrue();
            assertThat(chunk.blocks()).containsExactlyInAnyOrder(42, 99);
        }
    }

    @Nested
    class Remove {

        @Test
        void reportsUnknownAndKeepsATombstoneDuringALoad() {
            // Arrange
            long load = chunk.startLoad();

            // Act
            var previous = chunk.remove(42);
            chunk.completeLoad(load, set(42));

            // Assert
            assertThat(previous).as("an unloaded marker cannot be classified as natural").isEqualTo(UNKNOWN);
            assertThat(chunk.statusOf(42)).isEqualTo(NATURAL);
            assertThat(chunk.blocks()).as("the loaded marker must stay removed").isEmpty();
            assertThat(chunk.needsSave()).as("the removal must reach the database").isTrue();
        }

        @Test
        void doesNotRecordATombstoneOnceTheBaseIsComplete() {
            // Arrange
            chunk.completeLoad(chunk.startLoad(), set(42));

            // Act
            var previous = chunk.remove(42);

            // Assert
            assertThat(previous).isEqualTo(PLACED);
            assertThat(chunk.statusOf(42)).isEqualTo(NATURAL);
            assertThat(chunk.blocks()).isEmpty();
            assertThat(chunk.needsSave()).as("an empty set deletes the stored row").isTrue();
        }

        @Test
        void unchangedBlocksDoNotBecomeDirty() {
            // Arrange
            chunk.completeLoad(chunk.startLoad(), set(42));

            // Act
            boolean addedAgain = chunk.add(42);
            var removedMissing = chunk.remove(99);

            // Assert
            assertThat(addedAgain).isFalse();
            assertThat(removedMissing).isEqualTo(NATURAL);
            assertThat(chunk.isDirty()).isFalse();
        }
    }

    @Nested
    class FailLoad {

        @Test
        void allowsARetryAndPreservesLocalChanges() {
            // Arrange
            long failed = chunk.startLoad();
            chunk.add(42);

            // Act
            boolean failureAccepted = chunk.failLoad(failed);
            long retry = chunk.startLoad();
            boolean staleCompletion = chunk.completeLoad(failed, set(99));
            chunk.completeLoad(retry, set(43));

            // Assert
            assertThat(failureAccepted).isTrue();
            assertThat(staleCompletion).as("failed load ownership must not apply to the retry").isFalse();
            assertThat(chunk.blocks()).containsExactlyInAnyOrder(42, 43);
        }

        @Test
        void makesTheChunkNeedALoadAgain() {
            // Arrange
            long load = chunk.startLoad();

            // Act
            chunk.failLoad(load);

            // Assert
            assertThat(chunk.loadState()).isEqualTo(LoadState.FAILED);
            assertThat(chunk.needsLoad()).isTrue();
        }
    }

    @Nested
    class Deactivate {

        @Test
        void invalidatesARunningLoadAndKeepsTheOverlay() {
            // Arrange
            long oldLoad = chunk.startLoad();
            chunk.add(42);
            chunk.remove(43);

            // Act
            chunk.deactivate();
            boolean oldLoadAccepted = chunk.completeLoad(oldLoad, set(43));
            long recovery = chunk.startLoad();
            chunk.completeLoad(recovery, set(43, 44));

            // Assert
            assertThat(oldLoadAccepted).isFalse();
            assertThat(chunk.blocks()).containsExactlyInAnyOrder(42, 44);
            assertThat(chunk.generation()).as("each load owns a new generation").isGreaterThan(oldLoad);
        }

        @Test
        void keepsCompleteDataAndReportsUnknownUntilReactivated() {
            // Arrange
            chunk.initializeEmpty();
            chunk.add(42);

            // Act
            chunk.deactivate();

            // Assert
            assertThat(chunk.statusOf(42)).isEqualTo(UNKNOWN);
            assertThat(chunk.isUnused()).as("dirty data stays owned until it is persisted").isFalse();

            // Act
            boolean reloadNeeded = chunk.activate();

            // Assert
            assertThat(reloadNeeded).as("retained complete data needs no reload").isFalse();
            assertThat(chunk.statusOf(42)).isEqualTo(PLACED);
        }
    }

    @Nested
    class Changes {

        @Test
        void reactivateAnInactiveChunk() {
            // Arrange
            chunk.initializeEmpty();
            chunk.deactivate();

            // Act
            chunk.add(42);

            // Assert
            assertThat(chunk.statusOf(42)).isEqualTo(PLACED);
            assertThat(chunk.isUnused()).isFalse();
        }
    }

    @Nested
    class InitializeEmpty {

        @Test
        void makesAnUnloadedChunkCompleteAndDiscardsTombstones() {
            // Arrange
            chunk.remove(7);
            chunk.add(42);

            // Act
            chunk.initializeEmpty();

            // Assert
            assertThat(chunk.loadState()).isEqualTo(LoadState.READY);
            assertThat(chunk.statusOf(7)).isEqualTo(NATURAL);
            assertThat(chunk.statusOf(42)).isEqualTo(PLACED);
        }

        @Test
        void doesNotOverrideARunningLoad() {
            // Arrange
            long load = chunk.startLoad();

            // Act
            chunk.initializeEmpty();

            // Assert
            assertThat(chunk.loadState()).isEqualTo(LoadState.LOADING);
            assertThat(chunk.isLoadCurrent(load)).isTrue();
        }
    }

    @Nested
    class Acknowledge {

        @Test
        void leavesLaterChangesDirty() {
            // Arrange
            chunk.initializeEmpty();
            chunk.add(42);
            long firstGeneration = chunk.generation();
            long firstRevision = chunk.revision();
            chunk.add(43);

            // Act
            boolean accepted = chunk.acknowledge(firstGeneration, firstRevision);

            // Assert
            assertThat(accepted).isTrue();
            assertThat(chunk.isDirty()).isTrue();

            // Act
            boolean acknowledgedLatest = chunk.acknowledge(chunk.generation(), chunk.revision());

            // Assert
            assertThat(acknowledgedLatest).isTrue();
            assertThat(chunk.isDirty()).isFalse();
        }

        @Test
        void ignoresANewerRevisionBeingLowered() {
            // Arrange
            chunk.initializeEmpty();
            chunk.add(42);
            chunk.add(43);
            long generation = chunk.generation();
            long latest = chunk.revision();

            // Act
            chunk.acknowledge(generation, latest);
            chunk.acknowledge(generation, latest - 1);

            // Assert
            assertThat(chunk.isDirty()).isFalse();
        }

        @Test
        void ignoresASnapshotOfAnotherGeneration() {
            // Arrange
            var older = new TrackedChunk(generations::incrementAndGet);
            older.initializeEmpty();
            older.add(1);
            long olderGeneration = older.generation();
            long olderRevision = older.revision();
            chunk.initializeEmpty();
            chunk.add(43);

            // Act
            boolean accepted = chunk.acknowledge(olderGeneration, olderRevision);

            // Assert
            assertThat(accepted).as("an old acknowledgement must not clean a new entry").isFalse();
            assertThat(chunk.isDirty()).isTrue();
        }
    }

    @Nested
    class IsUnused {

        @Test
        void isTrueOnlyForInactiveAndPersistedChunks() {
            // Arrange
            chunk.initializeEmpty();
            chunk.add(42);
            chunk.deactivate();
            assertThat(chunk.isUnused()).isFalse();

            // Act
            chunk.acknowledge(chunk.generation(), chunk.revision());

            // Assert
            assertThat(chunk.isUnused()).isTrue();
        }
    }

    private static IntSet set(int... blocks) {
        return new IntOpenHashSet(blocks);
    }
}
