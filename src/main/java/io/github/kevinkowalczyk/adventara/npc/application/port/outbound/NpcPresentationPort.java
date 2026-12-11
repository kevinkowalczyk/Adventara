package io.github.kevinkowalczyk.adventara.npc.application.port.outbound;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentation;
import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.concurrent.CompletionStage;

/**
 * Owns static NPC presentation and technical entity identities behind an application contract.
 * Callers may use any thread; the adapter dispatches every live operation to its owning region
 * or entity context. Returned stages complete when the operation has actually finished.
 * Unsupported worlds and platform failures are returned explicitly, without automatic retries.
 */
public interface NpcPresentationPort {

    /**
     * Ensures that exactly one presentation exists for the given NPC identity.
     * Repeated requests for the same identity retain its existing presentation.
     *
     * @param presentation immutable identity, display name, world and location snapshot
     * @return creation or existing-presentation result, or an explicit world/platform failure
     * @throws NullPointerException if presentation is null
     */
    CompletionStage<NpcPresentationResult> ensurePresent(NpcPresentation presentation);

    /**
     * Removes the tracked presentation, retaining its cleanup handle if removal fails.
     * Repeating successful removal reports that the presentation is already absent.
     * Shutdown may prevent dispatch to another region; this is reported as a failure.
     *
     * @param npcId stable definition identity, never a technical entity identifier
     * @return actual removal, already-absent or platform-failure result
     * @throws NullPointerException if npcId is null
     */
    CompletionStage<NpcPresentationResult> remove(NpcId npcId);

    /**
     * Stops accepting creation work and completes requests that have not started on a platform
     * scheduler yet with a failure. Called once before the shutdown removals are queued.
     */
    void stopAccepting();
}
