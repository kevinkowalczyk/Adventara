package io.github.kevinkowalczyk.adventara.encounters.application.port.outbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/**
 * Platform boundary for spawning and removing entities in their owning execution contexts.
 * Calls are accepted from any thread; the adapter owns dispatch. Completion callbacks do not
 * imply ownership of player or region state.
 */
public interface EncounterEntitySpawner {

    /**
     * Spawns and assigns exactly one entity to the session. The adapter resolves suitable
     * surface positions and performs platform work on the appropriate region scheduler.
     * Failure must leave no unreported entity behind; partial adapter work is rolled back
     * before exceptional completion. If removal itself fails, an
     * {@link io.github.kevinkowalczyk.adventara.encounters.domain.exception.EncounterSpawnException}
     * reports the retained entity ID so the service can retry cleanup without releasing the session.
     * Successful IDs must be globally unique.
     *
     * @param session the session identity and its assigned player and NPC
     * @param spawn the definition's world, center and radius
     * @param target the configured enemy target to create
     * @return the entity ID only after spawning and session assignment have succeeded
     */
    CompletionStage<UUID> spawn(
            EncounterSession session,
            EncounterSpawn spawn,
            EnemyKey target
    );

    /**
     * Removes one entity using its owning entity scheduler; missing entities count as removed.
     * The operation must be idempotent and safe to retry after exceptional completion.
     *
     * @param entityId the entity to remove
     * @return completion after removal, or exceptional completion when removal cannot be confirmed
     */
    CompletionStage<Void> remove(UUID entityId);
}
