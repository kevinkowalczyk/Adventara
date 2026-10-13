package de.htwsaar.stl.adventara.quest.rewards.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItem;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RewardItemCatalogQueryServiceTest {

    private final RewardItem bread = RewardItem.plain("bread", new ItemKey("minecraft:bread"));
    private final RewardItemCatalogQueryService query =
            new RewardItemCatalogQueryService(() -> Map.of("bread", bread));

    @Test
    void find_ShouldResolveIdsInAnyCase() {
        assertThat(query.find("BREAD")).contains(bread);
        assertThat(query.find(" bread ")).contains(bread);
        assertThat(query.find("steak")).isEmpty();
        assertThat(query.ids()).containsExactly("bread");
    }
}
