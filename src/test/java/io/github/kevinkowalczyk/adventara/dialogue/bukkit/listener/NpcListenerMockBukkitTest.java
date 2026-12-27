package io.github.kevinkowalczyk.adventara.dialogue.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import io.github.kevinkowalczyk.adventara.npc.bukkit.NpcKeys;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryNpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingNpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.entity.EntityType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.VillagerMock;

class NpcListenerMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class OnPlayerInteractEntity {

        @Test
        void markedNpcInteractionDuringAnActiveDialogueIsCancelledWithoutReadingUnsupportedInput() {
            // Arrange
            var world = server.addSimpleWorld("village");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var villager = (VillagerMock) world.spawnEntity(new org.bukkit.Location(world, 1, 64, 1), EntityType.VILLAGER);
            var npcKey = NpcKeys.npcId(plugin);
            villager.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, "farmer");
            var catalog = new InMemoryNpcCatalogQuery(new NpcDefinition(
                    NpcId.of("farmer"), "Farmer Elin", null, "village", 1, 64, 1, 0));
            DialogueSessionQuery active = id -> id.equals(player.getUniqueId());
            var conversations = new RecordingDialogueConversationUseCase();
            var menus = new RecordingNpcQuestMenuPort();
            var progress = mock(QuestProgressRecorder.class);
            var listener = new NpcListener(plugin, menus, catalog, conversations, active, progress);
            server.getPluginManager().registerEvents(listener, plugin);

            // Act
            var event = new PlayerInteractEntityEvent(player, villager, EquipmentSlot.HAND);
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.isCancelled()).isTrue();
            assertThat(conversations.starts()).isEmpty();
            assertThat(menus.opens()).isEmpty();
            verifyNoInteractions(progress);
        }

        @Test
        void normalVillagerWithoutNpcPdcIsLeftUntouched() {
            // Arrange
            var world = server.addSimpleWorld("village");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var villager = world.spawnEntity(new org.bukkit.Location(world, 1, 64, 1), EntityType.VILLAGER);
            var menus = new RecordingNpcQuestMenuPort();
            var conversations = new RecordingDialogueConversationUseCase();
            var progress = mock(QuestProgressRecorder.class);
            var listener = new NpcListener(plugin, menus,
                    new InMemoryNpcCatalogQuery(), conversations, id -> false, progress);
            server.getPluginManager().registerEvents(listener, plugin);
            var event = new PlayerInteractEntityEvent(player, villager, EquipmentSlot.HAND);

            // Act
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.isCancelled()).isFalse();
            assertThat(conversations.starts()).isEmpty();
            assertThat(menus.opens()).isEmpty();
            verifyNoInteractions(progress);
        }

        @Test
        void markedEntityWithoutACatalogueDefinitionIsLeftUntouched() {
            // Arrange
            var world = server.addSimpleWorld("village");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var villager = world.spawnEntity(new org.bukkit.Location(world, 1, 64, 1), EntityType.VILLAGER);
            villager.getPersistentDataContainer().set(NpcKeys.npcId(plugin), PersistentDataType.STRING, "removed-npc");
            var menus = new RecordingNpcQuestMenuPort();
            var conversations = new RecordingDialogueConversationUseCase();
            var progress = mock(QuestProgressRecorder.class);
            var listener = new NpcListener(plugin, menus,
                    new InMemoryNpcCatalogQuery(), conversations, id -> false, progress);
            server.getPluginManager().registerEvents(listener, plugin);
            var event = new PlayerInteractEntityEvent(player, villager, EquipmentSlot.HAND);

            // Act
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.isCancelled()).isFalse();
            assertThat(conversations.starts()).isEmpty();
            assertThat(menus.opens()).isEmpty();
            verifyNoInteractions(progress);
        }

        @Test
        void offHandInteractionWithAKnownNpcIsCancelledWithoutStartingDialogue() {
            // Arrange
            var world = server.addSimpleWorld("village");
            var player = server.addPlayer();
            player.teleport(world.getSpawnLocation());
            var villager = world.spawnEntity(new org.bukkit.Location(world, 1, 64, 1), EntityType.VILLAGER);
            villager.getPersistentDataContainer().set(NpcKeys.npcId(plugin), PersistentDataType.STRING, "farmer");
            var catalog = new InMemoryNpcCatalogQuery(new NpcDefinition(
                    NpcId.of("farmer"), "Farmer Elin", null, "village", 1, 64, 1, 0));
            var conversations = new RecordingDialogueConversationUseCase();
            var menus = new RecordingNpcQuestMenuPort();
            var progress = mock(QuestProgressRecorder.class);
            var listener = new NpcListener(plugin, menus, catalog, conversations, id -> false, progress);
            server.getPluginManager().registerEvents(listener, plugin);
            var event = new PlayerInteractEntityEvent(player, villager, EquipmentSlot.OFF_HAND);

            // Act
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(event.isCancelled()).isTrue();
            assertThat(conversations.starts()).isEmpty();
            assertThat(menus.opens()).isEmpty();
            verifyNoInteractions(progress);
        }
    }
}
