package io.github.kevinkowalczyk.adventara.skills.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SkillSelectionLayoutTest {
    @ParameterizedTest
    @CsvSource({"0,27", "4,27", "7,27", "8,36", "14,36", "15,45", "28,54"})
    void inventorySize_ShouldReserveAnOuterBorder(int count, int size) {
        assertThat(SkillSelectionLayout.inventorySize(count)).isEqualTo(size);
    }

    @Test
    void slots_ShouldCenterFourSkillsWithSpaceBetweenThem() {
        assertThat(new int[] {
                SkillSelectionLayout.slotForItem(0, 4),
                SkillSelectionLayout.slotForItem(1, 4),
                SkillSelectionLayout.slotForItem(2, 4),
                SkillSelectionLayout.slotForItem(3, 4)
        }).containsExactly(10, 12, 14, 16);
    }

    @Test
    void slots_ShouldRemainUniqueAndInsideTheBorderForEverySupportedCount() {
        for (int count = 1; count <= 28; count++) {
            Set<Integer> slots = new HashSet<>();
            int size = SkillSelectionLayout.inventorySize(count);
            for (int index = 0; index < count; index++) {
                int slot = SkillSelectionLayout.slotForItem(index, count);
                assertThat(slot).isBetween(9, size - 10);
                assertThat(slot % 9).isBetween(1, 7);
                assertThat(slots.add(slot)).isTrue();
            }
        }
    }

    @Test
    void layout_ShouldRejectCountsAndIndicesOutsideItsCapacity() {
        assertThatThrownBy(() -> SkillSelectionLayout.inventorySize(29))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SkillSelectionLayout.inventorySize(-1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SkillSelectionLayout.slotForItem(4, 4))
                .isInstanceOf(IndexOutOfBoundsException.class);
    }
}
