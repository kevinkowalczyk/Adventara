package io.github.kevinkowalczyk.adventara.skills.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SkillSelectionLayoutTest {

    @Nested
    class InventorySize {

        @ParameterizedTest
        @CsvSource({"0,27", "4,27", "7,27", "8,36", "14,36", "15,45", "28,54"})
        void reservesAnOuterBorder(int count, int size) {
            // Act
            int inventorySize = SkillSelectionLayout.inventorySize(count);

            // Assert
            assertThat(inventorySize).isEqualTo(size);
        }
    }

    @Nested
    class Slots {

        @Test
        void centersFourSkillsWithSpaceBetweenThem() {
            // Act
            int[] slots = new int[] {
                    SkillSelectionLayout.slotForItem(0, 4),
                    SkillSelectionLayout.slotForItem(1, 4),
                    SkillSelectionLayout.slotForItem(2, 4),
                    SkillSelectionLayout.slotForItem(3, 4)
            };

            // Assert
            assertThat(slots).containsExactly(10, 12, 14, 16);
        }

        @Test
        void remainUniqueAndInsideTheBorderForEverySupportedCount() {
            for (int count = 1; count <= 28; count++) {
                // Arrange
                Set<Integer> slots = new HashSet<>();
                int size = SkillSelectionLayout.inventorySize(count);

                for (int index = 0; index < count; index++) {
                    // Act
                    int slot = SkillSelectionLayout.slotForItem(index, count);

                    // Assert
                    assertThat(slot).isBetween(9, size - 10);
                    assertThat(slot % 9).isBetween(1, 7);
                    assertThat(slots.add(slot)).isTrue();
                }
            }
        }
    }

    @Nested
    class Rejection {

        @Test
        void rejectsCountsAndIndicesOutsideItsCapacity() {
            // Assert
            assertThatThrownBy(() -> SkillSelectionLayout.inventorySize(29))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> SkillSelectionLayout.inventorySize(-1))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> SkillSelectionLayout.slotForItem(4, 4))
                    .isInstanceOf(IndexOutOfBoundsException.class);
        }
    }
}
