package io.github.kevinkowalczyk.adventara.quest.application.port.outbound;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import java.util.Set;

/** Checks whether an exact quest source exists and is appropriate on the active platform. */
public interface QuestSourceCatalog {

    /**
     * Checks a block identity during configuration validation.
     *
     * @param key non-null canonical identity to inspect
     * @return true if it identifies a supported block; false for unknown or non-block keys
     */
    boolean supportsBlock(BlockKey key);

    /**
     * Checks an enemy identity during configuration validation.
     *
     * @param key non-null canonical identity to inspect
     * @return true if it identifies a supported living enemy; false for unknown or unsuitable keys
     */
    boolean supportsEnemy(EnemyKey key);

    /**
     * Checks whether the platform defines a block tag during configuration validation.
     *
     * @param key non-null canonical tag identity
     * @return true for a defined block tag, including a currently empty tag
     */
    boolean supportsBlockTag(BlockTagKey key);

    /** @return immutable known block identities for configuration discovery */
    default Set<BlockKey> blockKeys() {
        return Set.of();
    }

    /** @return immutable known living enemy identities for configuration discovery */
    default Set<EnemyKey> enemyKeys() {
        return Set.of();
    }

    /** @return immutable known block tag identities for configuration discovery */
    default Set<BlockTagKey> blockTags() {
        return Set.of();
    }
}
