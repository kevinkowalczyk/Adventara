package io.github.kevinkowalczyk.adventara.quest.rewards.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.delivery.domain.ItemKey;
import org.junit.jupiter.api.Test;

class RewardItemTest {

    @Test
    void normalizeId_ShouldIgnoreCaseAndSurroundingSpace() {
        assertThat(RewardItem.normalizeId(" EXCALIBUR ")).isEqualTo("excalibur");
    }

    @Test
    void constructor_ShouldRequireANormalizedIdAndCopyEnchantments() {
        var item = new ItemKey("minecraft:bread");
        assertThatThrownBy(() -> RewardItem.plain("Bread", item)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RewardItem.plain("", item)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RewardItem.plain("bread", item).enchantments().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> new RewardItemEnchantment("minecraft:sharpness", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
