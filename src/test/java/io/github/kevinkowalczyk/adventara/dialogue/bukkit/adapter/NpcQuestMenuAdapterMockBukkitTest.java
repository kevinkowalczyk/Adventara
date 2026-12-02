package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingNpcQuestMenus;
import org.junit.jupiter.api.Test;

class NpcQuestMenuAdapterMockBukkitTest extends MockBukkitTestBase {
    @Test
    void dialogueAdapterDelegatesNpcIdentityAndNameToTheQuestMenuFacade() {
        var menus = new RecordingNpcQuestMenus();
        var adapter = new NpcQuestMenuAdapter(menus);
        var player = server.addPlayer();

        adapter.open(player.getUniqueId(), "farmer", "Farmer Elin");

        assertThat(menus.calls()).containsExactly(new RecordingNpcQuestMenus.Open(
                player.getUniqueId(), "farmer", "Farmer Elin"));
    }
}
