package io.github.kevinkowalczyk.adventara.quest.rewards.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import org.junit.jupiter.api.Test;

class RewardItemTest {

    @Test
    void normalizeIdIgnoresCaseAndSurroundingSpace() {
        // Act
        String normalized = RewardItem.normalizeId(" EXCALIBUR ");

        // Assert
        assertThat(normalized).isEqualTo("excalibur");
    }

    @Test
    void constructorRequiresANormalizedIdAndCopiesEnchantments() {
        // Arrange
        var item = new ItemKey("minecraft:bread");

        // Act & Assert
        assertThatThrownBy(() -> RewardItem.plain("Bread", item)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RewardItem.plain("", item)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RewardItem.plain("bread", item).enchantments().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> new RewardItemEnchantment("minecraft:sharpness", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
