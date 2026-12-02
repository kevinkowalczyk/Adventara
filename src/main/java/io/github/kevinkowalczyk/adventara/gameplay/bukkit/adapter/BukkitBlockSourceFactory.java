package io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.springframework.stereotype.Component;

/** Captures block identity and registered tag membership before abilities change the block. */
@Component
public class BukkitBlockSourceFactory {

    private final Map<Material, Set<BlockTagKey>> tagsByMaterial = loadTagMemberships();

    /**
     * Captures immutable source data in the block's owning execution context.
     *
     * @param material the original material, read before block-changing handlers
     * @return the original identity and tag memberships without retaining live platform objects
     */
    public BlockSource capture(Material material) {
        Objects.requireNonNull(material, "material");
        return new BlockSource(new BlockKey(material.getKey().toString()),
                tagsByMaterial.getOrDefault(material, Set.of()));
    }

    /** Indexes server startup definitions once so repeated ability breaks need no tag scans. */
    private static Map<Material, Set<BlockTagKey>> loadTagMemberships() {
        Map<Material, Set<BlockTagKey>> memberships = new EnumMap<>(Material.class);
        for (Tag<Material> tag : Bukkit.getTags(Tag.REGISTRY_BLOCKS, Material.class)) {
            BlockTagKey key = new BlockTagKey(tag.getKey().toString());
            for (Material material : tag.getValues()) {
                memberships.computeIfAbsent(material, ignored -> new HashSet<>()).add(key);
            }
        }
        memberships.replaceAll((material, tags) -> Set.copyOf(tags));
        return Map.copyOf(memberships);
    }
}
