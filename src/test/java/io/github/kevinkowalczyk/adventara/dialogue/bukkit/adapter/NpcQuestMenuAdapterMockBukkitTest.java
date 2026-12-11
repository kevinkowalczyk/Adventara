package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingNpcQuestMenus;
import org.junit.jupiter.api.Test;

class NpcQuestMenuAdapterMockBukkitTest extends MockBukkitTestBase {
    @Test
    void dialogueAdapterDelegatesNpcIdentityAndNameToTheQuestMenuFacade() {
        // Arrange
        var menus = new RecordingNpcQuestMenus();
        var adapter = new NpcQuestMenuAdapter(menus);
        var player = server.addPlayer();

        // Act
        adapter.open(player.getUniqueId(), NpcId.of("farmer"), "Farmer Elin");

        // Assert
        assertThat(menus.calls()).containsExactly(new RecordingNpcQuestMenus.Open(
                player.getUniqueId(), NpcId.of("farmer"), "Farmer Elin"));
    }
}
