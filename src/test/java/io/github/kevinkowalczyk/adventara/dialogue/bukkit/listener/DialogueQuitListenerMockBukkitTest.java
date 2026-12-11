package io.github.kevinkowalczyk.adventara.dialogue.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.RecordingDialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.Test;

class DialogueQuitListenerMockBukkitTest extends MockBukkitTestBase {
    @Test
    void endsTheCurrentDialogueOnQuitDeathTeleportAndWorldChange() {
        // Arrange
        var player = server.addPlayer();
        var nextWorld = server.addSimpleWorld("nether");
        var conversations = new RecordingDialogueConversationUseCase();
        server.getPluginManager().registerEvents(new DialogueQuitListener(conversations), plugin);

        // Act
        server.getPluginManager().callEvent(new PlayerQuitEvent(player, net.kyori.adventure.text.Component.empty()));
        server.getPluginManager().callEvent(new PlayerDeathEvent(player,
                DamageSource.builder(DamageType.GENERIC).build(), List.of(), 0,
                net.kyori.adventure.text.Component.empty(), true));
        server.getPluginManager().callEvent(new PlayerTeleportEvent(player, player.getLocation(),
                player.getLocation().clone().add(1, 0, 0)));
        server.getPluginManager().callEvent(new PlayerChangedWorldEvent(player, nextWorld));

        // Assert
        assertThat(conversations.ended()).containsExactly(
                player.getUniqueId(), player.getUniqueId(), player.getUniqueId(), player.getUniqueId());
    }
}
