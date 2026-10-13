package de.htwsaar.stl.adventara.quest.rewards.application.port;

import de.htwsaar.stl.adventara.delivery.domain.ItemKey;

/** Checks reward item definitions against the running platform during configuration validation. */
public interface RewardItemTypeCatalog {

    /** @return whether the key names an obtainable item type */
    boolean supportsItem(ItemKey item);

    /** @return whether the namespaced key names a known enchantment */
    boolean supportsEnchantment(String enchantment);

    /**
     * Must only be called for a supported item and enchantment.
     *
     * @return whether the enchantment can be applied to the item type in vanilla
     */
    boolean canEnchant(ItemKey item, String enchantment);
}
