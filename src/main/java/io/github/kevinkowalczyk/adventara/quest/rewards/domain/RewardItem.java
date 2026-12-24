package io.github.kevinkowalczyk.adventara.quest.rewards.domain;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * An item that quests can grant, defined once in {@code rewards.yml} and referenced by its id.
 * The quantity belongs to the quest reward, not to this definition.
 *
 * @param id normalized reference id, see {@link #normalizeId(String)}
 * @param item vanilla item type, e.g. {@code minecraft:netherite_sword}
 * @param displayName custom item name; empty keeps the vanilla name
 * @param enchantments enchantments applied to every granted item, in definition order
 */
public record RewardItem(
        String id,
        ItemKey item,
        Optional<String> displayName,
        List<RewardItemEnchantment> enchantments
) {

    public RewardItem {
        Objects.requireNonNull(id, "id");
        if (!id.equals(normalizeId(id)) || id.isEmpty()) {
            throw new IllegalArgumentException("Reward item id must be normalized: " + id);
        }
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(displayName, "displayName");
        enchantments = List.copyOf(enchantments);
    }

    /** A plain item without custom name or enchantments. */
    public static RewardItem plain(String id, ItemKey item) {
        return new RewardItem(id, item, Optional.empty(), List.of());
    }

    /**
     * Reward ids are case-insensitive, so quests may write {@code EXCALIBUR} or {@code excalibur}.
     *
     * @return the trimmed, lower-case id
     */
    public static String normalizeId(String id) {
        return id.strip().toLowerCase(Locale.ROOT);
    }
}
