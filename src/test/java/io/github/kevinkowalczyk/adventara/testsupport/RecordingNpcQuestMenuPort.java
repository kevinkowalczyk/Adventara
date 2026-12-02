package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.npc.application.port.NpcQuestMenuPort;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Records cross-feature NPC quest-menu navigation. */
public final class RecordingNpcQuestMenuPort implements NpcQuestMenuPort {
    private final List<Open> opens = new ArrayList<>();

    @Override
    public void open(UUID player, String npcId, String displayName) {
        opens.add(new Open(player, npcId, displayName));
    }

    public List<Open> opens() {
        return List.copyOf(opens);
    }

    public record Open(UUID player, String npcId, String displayName) {}
}
