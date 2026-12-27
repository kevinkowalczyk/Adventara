package io.github.kevinkowalczyk.adventara.quest.application.port.outbound;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;

/** Checks whether an item can be produced by a crafting recipe on the running server. */
public interface CraftableItemCatalog {

    /** @return whether the item has at least one crafting recipe (shaped, shapeless or complex) */
    boolean isCraftable(ItemKey item);
}
