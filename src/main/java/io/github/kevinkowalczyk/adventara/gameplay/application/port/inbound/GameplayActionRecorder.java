package io.github.kevinkowalczyk.adventara.gameplay.application.port.inbound;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import java.util.UUID;

/**
 * Records gameplay actions captured by platform listeners as independent quest and skill outcomes.
 * Calls run synchronously in the caller's context and perform no scheduler switch.
 */
public interface GameplayActionRecorder {

    /**
     * Records one eligible block action; eligibility is decided by the incoming adapter.
     * Resolver calls are side-effect free and XP is awarded at most once for this invocation.
     *
     * @param player the player responsible for the action
     * @param source the snapshot captured before block-changing handlers
     */
    void recordBlockBreak(UUID player, BlockSource source);

    /**
     * Records one kill attributed by the incoming adapter, retaining the death-time position.
     * This method performs no entity lookup or scheduler switch.
     *
     * @param player the killer determined by the platform event
     * @param source the enemy identity captured at death
     * @param position the killed enemy's position at death, not the player's position
     */
    void recordEntityKill(UUID player, EnemyKey source, WorldPosition position);
}
