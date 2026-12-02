package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.util.Optional;
import java.util.Set;

/** Read access to the reward item definitions for quest validation and quest menus. */
public interface RewardItemCatalogQuery {

    /** @param id reward id in any case */
    Optional<RewardItem> find(String id);

    /** @return the normalized ids of all defined reward items */
    Set<String> ids();
}
