package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.quest.rewards.application.port.RewardItemTypeCatalog;
import java.util.Map;
import java.util.Set;

/**
 * Explicit platform fixture for reward definitions without Minecraft registries.
 *
 * @param enchantableItems the items each enchantment can be applied to
 */
public record TestRewardItemTypeCatalog(
        Set<String> items, Map<String, Set<String>> enchantableItems
) implements RewardItemTypeCatalog {

    public TestRewardItemTypeCatalog {
        items = Set.copyOf(items);
        enchantableItems = Map.copyOf(enchantableItems);
    }

    /** Covers the bundled {@code rewards.yml}. */
    public static TestRewardItemTypeCatalog vanilla() {
        Set<String> weapons = Set.of("minecraft:netherite_sword", "minecraft:diamond_sword", "minecraft:iron_sword");
        return new TestRewardItemTypeCatalog(
                Set.of("minecraft:bread", "minecraft:tropical_fish", "minecraft:cooked_beef",
                        "minecraft:iron_ingot", "minecraft:emerald", "minecraft:diamond",
                        "minecraft:gold_nugget", "minecraft:netherite_sword", "minecraft:diamond_sword",
                        "minecraft:iron_sword", "minecraft:bow"),
                Map.of("minecraft:sharpness", weapons,
                        "minecraft:unbreaking", Set.of("minecraft:netherite_sword", "minecraft:diamond_sword",
                                "minecraft:iron_sword", "minecraft:bow"),
                        "minecraft:power", Set.of("minecraft:bow")));
    }

    @Override
    public boolean supportsItem(ItemKey item) {
        return items.contains(item.namespacedKey());
    }

    @Override
    public boolean supportsEnchantment(String enchantment) {
        return enchantableItems.containsKey(enchantment);
    }

    @Override
    public boolean canEnchant(ItemKey item, String enchantment) {
        return enchantableItems.getOrDefault(enchantment, Set.of()).contains(item.namespacedKey());
    }
}
