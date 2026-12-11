package io.github.kevinkowalczyk.adventara.bukkit.gui.lore;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.ClickKind;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LoreBuilderTest {

    @Nested
    class Text {

        @Test
        void wrapsAtThirtyTwoCharactersOnWordBoundaries() {
            // Act
            Lore lore = new LoreBuilder()
                    .text("The raiders gather north of Ashwood and the watch needs every hand it can get.")
                    .build();

            // Assert
            assertThat(lore.plainLines())
                    .containsExactly(
                            "The raiders gather north of",
                            "Ashwood and the watch needs",
                            "every hand it can get.")
                    .allSatisfy(line -> assertThat(line.length()).isLessThanOrEqualTo(LoreBuilder.WIDTH));
        }

        @Test
        void breaksWordsLongerThanALine() {
            // Act
            Lore lore = new LoreBuilder().text("x".repeat(40)).build();

            // Assert
            assertThat(lore.plainLines()).containsExactly("x".repeat(32), "x".repeat(8));
        }

        @Test
        void keepsExplicitLineBreaksAndSkipsBlankText() {
            // Act
            Lore lore = new LoreBuilder().text("First\nSecond").text("   ").build();

            // Assert
            assertThat(lore.plainLines()).containsExactly("First", "Second");
        }
    }

    @Nested
    class Progress {

        @ParameterizedTest
        @CsvSource({
                "0, 10, ▱▱▱▱▱▱▱▱▱▱ 0 / 10",
                "3, 10, ▰▰▰▱▱▱▱▱▱▱ 3 / 10",
                "10, 10, ▰▰▰▰▰▰▰▰▰▰ 10 / 10",
                "15, 10, ▰▰▰▰▰▰▰▰▰▰ 10 / 10",
                "-2, 10, ▱▱▱▱▱▱▱▱▱▱ 0 / 10",
                "0, 0, ▰▰▰▰▰▰▰▰▰▰ 0 / 0",
                "7, 12, ▰▰▰▰▰▱▱▱▱▱ 7 / 12"
        })
        void drawsAClampedTenCellBar(int current, int required, String expected) {
            // Act
            Lore lore = new LoreBuilder().progress(current, required).build();

            // Assert
            assertThat(lore.plainLines()).containsExactly(expected);
        }

        @Test
        void colorsACompleteBarAsDone() {
            // Act
            LoreLine complete = LoreBuilder.progressLine(4, 4);
            LoreLine partial = LoreBuilder.progressLine(1, 4);

            // Assert
            assertThat(complete.segments().getFirst().color()).isEqualTo(MenuColor.DONE);
            assertThat(partial.segments().getFirst().color()).isEqualTo(MenuColor.ACTIVE);
        }
    }

    @Nested
    class Blank {

        @Test
        void neverProducesLeadingTrailingOrDoubleEmptyLines() {
            // Act
            Lore lore = new LoreBuilder()
                    .blank()
                    .heading("Objectives")
                    .blank()
                    .blank()
                    .text("Collect logs")
                    .blank()
                    .build();

            // Assert
            assertThat(lore.plainLines()).containsExactly("Objectives", "", "Collect logs");
        }
    }

    @Nested
    class Hints {

        @Test
        void areListedLastInLeftRightShiftOrder() {
            // Act
            Lore lore = new LoreBuilder()
                    .hint(ClickKind.SHIFT_LEFT, "Claim rewards")
                    .heading("Defend Ashwood")
                    .hint(ClickKind.RIGHT, "Track")
                    .hint(ClickKind.LEFT, "Open details")
                    .build();

            // Assert
            assertThat(lore.plainLines()).containsExactly(
                    "Defend Ashwood",
                    "",
                    "▸ Left-click · Open details",
                    "▸ Right-click · Track",
                    "▸ Shift + Left-click · Claim rewards");
        }

        @Test
        void doNotAddASeparatorWithoutContent() {
            // Act
            Lore lore = new LoreBuilder().blank().hint(ClickKind.LEFT, "Open").build();

            // Assert
            assertThat(lore.plainLines()).containsExactly("▸ Left-click · Open");
        }

        @Test
        void highlightTheClickKey() {
            // Act
            LoreLine hint = new LoreBuilder().hint(ClickKind.LEFT, "Open").build().lines().getFirst();

            // Assert
            assertThat(hint.segments()).extracting(LoreSegment::color)
                    .containsExactly(MenuColor.HINT, MenuColor.KEY, MenuColor.HINT);
        }
    }

    @Nested
    class Append {

        @Test
        void keepsPreparedLinesBeforeHints() {
            // Arrange
            Lore summary = new LoreBuilder().text("2 ready to claim").build();

            // Act
            Lore lore = new LoreBuilder().hint(ClickKind.LEFT, "Open").append(summary).build();

            // Assert
            assertThat(lore.plainLines()).containsExactly("2 ready to claim", "", "▸ Left-click · Open");
        }
    }

    @Nested
    class KeyValue {

        @Test
        void separatesKeyAndValueColors() {
            // Act
            LoreLine line = new LoreBuilder().keyValue("Target", "Zombie").build().lines().getFirst();

            // Assert
            assertThat(line.plainText()).isEqualTo("Target: Zombie");
            assertThat(line.segments()).extracting(LoreSegment::color)
                    .containsExactly(MenuColor.SECONDARY, MenuColor.TEXT);
        }
    }
}
