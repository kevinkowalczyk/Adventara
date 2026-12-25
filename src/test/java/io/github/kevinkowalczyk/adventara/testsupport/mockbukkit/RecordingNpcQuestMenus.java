package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc.NpcQuestMenus;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Records calls to the shared NPC quest-menu facade without mocking Bukkit types. */
public final class RecordingNpcQuestMenus extends NpcQuestMenus {
    private final List<Open> calls = new ArrayList<>();

    public RecordingNpcQuestMenus() {
        super(null, null, null, null);
    }

    @Override
    public void open(UUID playerId, NpcId npcId, String npcName) {
        calls.add(new Open(playerId, npcId, npcName));
    }

    public List<Open> calls() {
        return List.copyOf(calls);
    }

    public record Open(UUID playerId, NpcId npcId, String displayName) {}
}
