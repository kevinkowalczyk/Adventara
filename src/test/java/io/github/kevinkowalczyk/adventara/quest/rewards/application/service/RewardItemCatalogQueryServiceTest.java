package io.github.kevinkowalczyk.adventara.quest.rewards.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RewardItemCatalogQueryServiceTest {

    private final RewardItem bread = RewardItem.plain("bread", new ItemKey("minecraft:bread"));
    private final RewardItemCatalogQueryService query =
            new RewardItemCatalogQueryService(() -> Map.of("bread", bread));

    @Test
    void resolvesIdsInAnyCase() {
        // Act
        var upper = query.find("BREAD");
        var padded = query.find(" bread ");
        var missing = query.find("steak");
        var ids = query.ids();

        // Assert
        assertThat(upper).contains(bread);
        assertThat(padded).contains(bread);
        assertThat(missing).isEmpty();
        assertThat(ids).containsExactly("bread");
    }
}
