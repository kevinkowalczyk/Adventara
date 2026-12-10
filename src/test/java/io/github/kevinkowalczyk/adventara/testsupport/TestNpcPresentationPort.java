package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentation;
import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcPresentationPort;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory presentation adapter for application integration tests without Bukkit. */
public final class TestNpcPresentationPort implements NpcPresentationPort {

    private final Set<NpcId> presented = ConcurrentHashMap.newKeySet();

    @Override
    public CompletionStage<NpcPresentationResult> ensurePresent(NpcPresentation presentation) {
        return CompletableFuture.completedStage(presented.add(presentation.id())
                ? NpcPresentationResult.created() : NpcPresentationResult.alreadyPresent());
    }

    @Override
    public void stopAccepting() {
        // Nothing is scheduled in tests.
    }

    @Override
    public CompletionStage<NpcPresentationResult> remove(NpcId npcId) {
        return CompletableFuture.completedStage(presented.remove(npcId)
                ? NpcPresentationResult.removed() : NpcPresentationResult.alreadyAbsent());
    }
}
