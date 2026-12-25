package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.NpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Records cross-feature NPC quest-menu navigation. */
public final class RecordingNpcQuestMenuPort implements NpcQuestMenuPort {
    private final List<Open> opens = new ArrayList<>();

    @Override
    public void open(UUID player, NpcId npcId, String displayName) {
        opens.add(new Open(player, npcId, displayName));
    }

    public List<Open> opens() {
        return List.copyOf(opens);
    }

    public record Open(UUID player, NpcId npcId, String displayName) {}
}
