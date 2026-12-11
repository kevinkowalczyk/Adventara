package io.github.kevinkowalczyk.adventara.npc.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentation;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationStatus;
import io.github.kevinkowalczyk.adventara.npc.bukkit.NpcKeys;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class BukkitNpcPresentationAdapterMockBukkitTest extends MockBukkitTestBase {
    @Test
    void ensureCreatesNamedMarkedVillagerOnceAndRemoveIsIdempotent() {
        // Arrange
        var world = server.addSimpleWorld("village");
        world.getChunkAt(0, 0);
        // MockBukkit treats the primary test thread as owner of every region.
        assertThat(Bukkit.isOwnedByCurrentRegion(world, 0, 0)).isTrue();
        var adapter = new BukkitNpcPresentationAdapter(plugin);
        var presentation = new NpcPresentation(NpcId.of("farmer"), "Farmer Elin", "village", 2.5, 64, 3.5, 90);

        // Act
        var createdStage = adapter.ensurePresent(presentation).toCompletableFuture();
        server.getScheduler().performTicks(1);
        assertThat(createdStage).isCompleted();
        var created = createdStage.join();
        var existingStage = adapter.ensurePresent(presentation).toCompletableFuture();
        server.getScheduler().performTicks(1);
        assertThat(existingStage).isCompleted();
        var existing = existingStage.join();
        var villager = world.getEntitiesByClass(Villager.class).iterator().next();

        // Assert
        assertThat(created.status()).isEqualTo(NpcPresentationStatus.CREATED);
        assertThat(existing.status()).isEqualTo(NpcPresentationStatus.ALREADY_PRESENT);
        assertThat(world.getEntitiesByClass(Villager.class)).hasSize(1);
        assertThat(PlainTextComponentSerializer.plainText().serialize(villager.customName()))
                .isEqualTo("Farmer Elin");
        assertThat(villager.isInvulnerable()).isTrue();
        assertThat(villager.hasAI()).isFalse();
        assertThat(villager.isPersistent()).isFalse();
        assertThat(villager.getPersistentDataContainer().get(NpcKeys.npcId(plugin), PersistentDataType.STRING))
                .isEqualTo("farmer");
        assertThat(villager.getLocation().getYaw()).isEqualTo(90.0f);

        // Act
        var removalStage = adapter.remove(NpcId.of("farmer")).toCompletableFuture();
        server.getScheduler().performTicks(1);

        // Assert
        assertThat(removalStage).isCompleted();
        assertThat(removalStage.join().status())
                .isEqualTo(NpcPresentationStatus.REMOVED);

        // Act
        var repeatedRemovalStage = adapter.remove(NpcId.of("farmer")).toCompletableFuture();
        server.getScheduler().performTicks(1);

        // Assert
        assertThat(repeatedRemovalStage).isCompleted();
        assertThat(repeatedRemovalStage.join().status())
                .isEqualTo(NpcPresentationStatus.ALREADY_ABSENT);
        assertThat(villager.isValid()).isFalse();
    }

    @Test
    void ensureReportsMissingWorldAndRejectsNewCreationAfterShutdown() {
        // Arrange
        var adapter = new BukkitNpcPresentationAdapter(plugin);

        // Act
        var missingWorld = adapter.ensurePresent(new NpcPresentation(NpcId.of("missing"), "Missing", "unknown",
                0, 64, 0, 0)).toCompletableFuture();

        // Assert
        assertThat(missingWorld).isCompleted();
        assertThat(missingWorld.join().status())
                .isEqualTo(NpcPresentationStatus.WORLD_UNAVAILABLE);

        // Arrange
        adapter.stopAccepting();

        // Act
        var failure = adapter.ensurePresent(new NpcPresentation(NpcId.of("late"), "Late", "unknown",
                0, 64, 0, 0)).toCompletableFuture();

        // Assert
        assertThat(failure).isCompleted();
        var rejected = failure.join();
        assertThat(rejected.status()).isEqualTo(NpcPresentationStatus.FAILED);
        assertThat(rejected.detail()).contains("shutting down");
    }

}
