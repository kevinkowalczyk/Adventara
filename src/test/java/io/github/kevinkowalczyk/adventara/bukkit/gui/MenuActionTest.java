package io.github.kevinkowalczyk.adventara.bukkit.gui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MenuActionTest {

    @Test
    void hints_ShouldListOnlyLabeledBindingsInClickOrder() {
        MenuAction action = MenuAction.builder()
                .shiftLeft("Accept", () -> { })
                .on(ClickKind.RIGHT, null, () -> { })
                .left("Open details", () -> { })
                .build();

        assertThat(action.hints()).containsExactly(
                new MenuHint(ClickKind.LEFT, "Open details"),
                new MenuHint(ClickKind.SHIFT_LEFT, "Accept"));
    }

    @Test
    void handler_ShouldRunOnlyTheBoundClick() {
        List<String> calls = new ArrayList<>();
        MenuAction action = MenuAction.builder().right("Track", () -> calls.add("track")).build();

        action.handler(ClickKind.RIGHT).ifPresent(Runnable::run);

        assertThat(calls).containsExactly("track");
        assertThat(action.handler(ClickKind.LEFT)).isEmpty();
    }

    @Test
    void clickKind_ShouldMapTheThreeSupportedClicks() {
        assertThat(MenuClickListener.clickKind(ClickType.LEFT)).contains(ClickKind.LEFT);
        assertThat(MenuClickListener.clickKind(ClickType.RIGHT)).contains(ClickKind.RIGHT);
        assertThat(MenuClickListener.clickKind(ClickType.SHIFT_LEFT)).contains(ClickKind.SHIFT_LEFT);
    }

    @ParameterizedTest
    @EnumSource(value = ClickType.class, names = {"LEFT", "RIGHT", "SHIFT_LEFT"},
            mode = EnumSource.Mode.EXCLUDE)
    void clickKind_ShouldIgnoreEveryOtherClick(ClickType click) {
        assertThat(MenuClickListener.clickKind(click)).isEmpty();
    }

    @Test
    void layout_ShouldOfferTwentyEightContentSlotsInsideTheFrame() {
        assertThat(MenuLayout.CONTENT).hasSize(28).startsWith(10, 11).endsWith(42, 43)
                .noneMatch(slot -> slot % 9 == 0 || slot % 9 == 8);
        assertThat(MenuLayout.centeredRow(2, 3)).containsExactly(21, 22, 23);
        assertThat(MenuLayout.centeredRow(1, 9)).containsExactly(10, 11, 12, 13, 14, 15, 16);
    }
}
