package io.github.kevinkowalczyk.adventara.bukkit.gui.lore;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.ClickKind;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LoreBuilderTest {

    @Test
    void text_ShouldWrapAtThirtyTwoCharactersOnWordBoundaries() {
        Lore lore = new LoreBuilder()
                .text("The raiders gather north of Ashwood and the watch needs every hand it can get.")
                .build();

        assertThat(lore.plainLines())
                .containsExactly(
                        "The raiders gather north of",
                        "Ashwood and the watch needs",
                        "every hand it can get.")
                .allSatisfy(line -> assertThat(line.length()).isLessThanOrEqualTo(LoreBuilder.WIDTH));
    }

    @Test
    void text_ShouldBreakWordsLongerThanALine() {
        Lore lore = new LoreBuilder().text("x".repeat(40)).build();

        assertThat(lore.plainLines()).containsExactly("x".repeat(32), "x".repeat(8));
    }

    @Test
    void text_ShouldKeepExplicitLineBreaksAndSkipBlankText() {
        Lore lore = new LoreBuilder().text("First\nSecond").text("   ").build();

        assertThat(lore.plainLines()).containsExactly("First", "Second");
    }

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
    void progress_ShouldDrawAClampedTenCellBar(int current, int required, String expected) {
        Lore lore = new LoreBuilder().progress(current, required).build();

        assertThat(lore.plainLines()).containsExactly(expected);
    }

    @Test
    void progress_ShouldColorACompleteBarAsDone() {
        LoreLine complete = LoreBuilder.progressLine(4, 4);
        LoreLine partial = LoreBuilder.progressLine(1, 4);

        assertThat(complete.segments().getFirst().color()).isEqualTo(MenuColor.DONE);
        assertThat(partial.segments().getFirst().color()).isEqualTo(MenuColor.ACTIVE);
    }

    @Test
    void blank_ShouldNeverProduceLeadingTrailingOrDoubleEmptyLines() {
        Lore lore = new LoreBuilder()
                .blank()
                .heading("Objectives")
                .blank()
                .blank()
                .text("Collect logs")
                .blank()
                .build();

        assertThat(lore.plainLines()).containsExactly("Objectives", "", "Collect logs");
    }

    @Test
    void hints_ShouldBeListedLastInLeftRightShiftOrder() {
        Lore lore = new LoreBuilder()
                .hint(ClickKind.SHIFT_LEFT, "Claim rewards")
                .heading("Defend Ashwood")
                .hint(ClickKind.RIGHT, "Track")
                .hint(ClickKind.LEFT, "Open details")
                .build();

        assertThat(lore.plainLines()).containsExactly(
                "Defend Ashwood",
                "",
                "▸ Left-click · Open details",
                "▸ Right-click · Track",
                "▸ Shift + Left-click · Claim rewards");
    }

    @Test
    void hints_ShouldNotAddASeparatorWithoutContent() {
        Lore lore = new LoreBuilder().blank().hint(ClickKind.LEFT, "Open").build();

        assertThat(lore.plainLines()).containsExactly("▸ Left-click · Open");
    }

    @Test
    void hints_ShouldHighlightTheClickKey() {
        LoreLine hint = new LoreBuilder().hint(ClickKind.LEFT, "Open").build().lines().getFirst();

        assertThat(hint.segments()).extracting(LoreSegment::color)
                .containsExactly(MenuColor.HINT, MenuColor.KEY, MenuColor.HINT);
    }

    @Test
    void append_ShouldKeepPreparedLinesBeforeHints() {
        Lore summary = new LoreBuilder().text("2 ready to claim").build();

        Lore lore = new LoreBuilder().hint(ClickKind.LEFT, "Open").append(summary).build();

        assertThat(lore.plainLines()).containsExactly("2 ready to claim", "", "▸ Left-click · Open");
    }

    @Test
    void keyValue_ShouldSeparateKeyAndValueColors() {
        LoreLine line = new LoreBuilder().keyValue("Target", "Zombie").build().lines().getFirst();

        assertThat(line.plainText()).isEqualTo("Target: Zombie");
        assertThat(line.segments()).extracting(LoreSegment::color)
                .containsExactly(MenuColor.SECONDARY, MenuColor.TEXT);
    }
}
