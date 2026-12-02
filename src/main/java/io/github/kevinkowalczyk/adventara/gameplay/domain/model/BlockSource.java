package io.github.kevinkowalczyk.adventara.gameplay.domain.model;

import java.util.Objects;
import java.util.Set;

/**
 * Original block identity and immutable tag membership captured before handlers change the block.
 *
 * @param key the original block identity
 * @param tags the original block's registered tags
 */
public record BlockSource(BlockKey key, Set<BlockTagKey> tags) {

    private static final BlockTagKey LOGS = BlockTagKey.minecraft("logs");
    private static final BlockTagKey WOOL = BlockTagKey.minecraft("wool");

    public BlockSource {
        Objects.requireNonNull(key, "key");
        tags = Set.copyOf(tags);
    }

    /** Creates a small source fixture containing only the skill-relevant vanilla tags. */
    public BlockSource(BlockKey key, boolean log, boolean wool) {
        this(key, log ? (wool ? Set.of(LOGS, WOOL) : Set.of(LOGS))
                : (wool ? Set.of(WOOL) : Set.of()));
    }

    /** Returns whether this snapshot belongs to the vanilla logs tag for skill classification. */
    public boolean log() {
        return tags.contains(LOGS);
    }

    /** Returns whether this snapshot belongs to the vanilla wool tag for skill classification. */
    public boolean wool() {
        return tags.contains(WOOL);
    }
}
