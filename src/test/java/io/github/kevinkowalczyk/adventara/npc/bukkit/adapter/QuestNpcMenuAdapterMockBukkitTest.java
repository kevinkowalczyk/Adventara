package io.github.kevinkowalczyk.adventara.npc.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingNpcQuestMenus;
import org.junit.jupiter.api.Test;

class QuestNpcMenuAdapterMockBukkitTest extends MockBukkitTestBase {
    @Test
    void npcAdapterDelegatesNpcIdentityAndDisplayNameToTheQuestMenuFacade() {
        var menus = new RecordingNpcQuestMenus();
        var adapter = new QuestNpcMenuAdapter(menus);
        var player = server.addPlayer();

        adapter.open(player.getUniqueId(), NpcId.of("farmer"), "Farmer Elin");

        assertThat(menus.calls()).containsExactly(new RecordingNpcQuestMenus.Open(
                player.getUniqueId(), NpcId.of("farmer"), "Farmer Elin"));
    }
}
