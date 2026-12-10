package io.github.kevinkowalczyk.adventara.quest.bukkit.adapter.target;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestSourceCatalog;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Tag;
import org.bukkit.block.BlockType;
import org.bukkit.entity.EntityType;
import org.springframework.stereotype.Component;

/** Validates and lists concrete quest sources against the running server's definitions. */
@Component
public class BukkitQuestSourceCatalog implements QuestSourceCatalog {

    @Override
    public boolean supportsBlock(BlockKey key) {
        Objects.requireNonNull(key, "key");
        BlockType block = Registry.BLOCK.get(NamespacedKey.fromString(key.namespacedKey()));
        return block != null && !block.isAir();
    }

    @Override
    public boolean supportsEnemy(EnemyKey key) {
        Objects.requireNonNull(key, "key");
        return enemyKeys().contains(key);
    }

    @Override
    public boolean supportsBlockTag(BlockTagKey key) {
        Objects.requireNonNull(key, "key");
        return Bukkit.getTag(Tag.REGISTRY_BLOCKS,
                NamespacedKey.fromString(key.namespacedKey()), Material.class) != null;
    }

    @Override
    public Set<BlockKey> blockKeys() {
        Set<BlockKey> keys = new HashSet<>();
        for (BlockType block : Registry.BLOCK) {
            if (!block.isAir()) {
                keys.add(new BlockKey(block.getKey().toString()));
            }
        }
        return Set.copyOf(keys);
    }

    @Override
    public Set<EnemyKey> enemyKeys() {
        Set<EnemyKey> keys = new HashSet<>();
        for (EntityType type : EntityType.values()) {
            if (type != EntityType.UNKNOWN && type != EntityType.PLAYER && type.isAlive()) {
                keys.add(new EnemyKey(type.getKey().toString()));
            }
        }
        return Set.copyOf(keys);
    }

    @Override
    public Set<BlockTagKey> blockTags() {
        Set<BlockTagKey> keys = new HashSet<>();
        for (Tag<Material> tag : Bukkit.getTags(Tag.REGISTRY_BLOCKS, Material.class)) {
            keys.add(new BlockTagKey(tag.getKey().toString()));
        }
        return Set.copyOf(keys);
    }
}
