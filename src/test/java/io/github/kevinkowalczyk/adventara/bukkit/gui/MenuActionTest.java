package io.github.kevinkowalczyk.adventara.bukkit.gui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MenuActionTest {

    @Nested
    class Hints {

        @Test
        void listOnlyLabeledBindingsInClickOrder() {
            // Arrange
            MenuAction action = MenuAction.builder()
                    .shiftLeft("Accept", () -> { })
                    .on(ClickKind.RIGHT, null, () -> { })
                    .left("Open details", () -> { })
                    .build();

            // Act
            var hints = action.hints();

            // Assert
            assertThat(hints).containsExactly(
                    new MenuHint(ClickKind.LEFT, "Open details"),
                    new MenuHint(ClickKind.SHIFT_LEFT, "Accept"));
        }
    }

    @Nested
    class Handler {

        @Test
        void runsOnlyTheBoundClick() {
            // Arrange
            List<String> calls = new ArrayList<>();
            MenuAction action = MenuAction.builder().right("Track", () -> calls.add("track")).build();

            // Act
            action.handler(ClickKind.RIGHT).ifPresent(Runnable::run);

            // Assert
            assertThat(calls).containsExactly("track");
            assertThat(action.handler(ClickKind.LEFT)).isEmpty();
        }
    }

    @Nested
    class MouseClicks {

        @Test
        void mapsTheThreeSupportedClicks() {
            // Act & Assert
            assertThat(MenuClickListener.clickKind(ClickType.LEFT)).contains(ClickKind.LEFT);
            assertThat(MenuClickListener.clickKind(ClickType.RIGHT)).contains(ClickKind.RIGHT);
            assertThat(MenuClickListener.clickKind(ClickType.SHIFT_LEFT)).contains(ClickKind.SHIFT_LEFT);
        }

        @ParameterizedTest
        @EnumSource(value = ClickType.class, names = {"LEFT", "RIGHT", "SHIFT_LEFT"},
                mode = EnumSource.Mode.EXCLUDE)
        void ignoresEveryOtherClick(ClickType click) {
            // Act & Assert
            assertThat(MenuClickListener.clickKind(click)).isEmpty();
        }
    }

    @Nested
    class Layout {

        @Test
        void offersTwentyEightContentSlotsInsideTheFrame() {
            // Act & Assert
            assertThat(MenuLayout.CONTENT).hasSize(28).startsWith(10, 11).endsWith(42, 43)
                    .noneMatch(slot -> slot % 9 == 0 || slot % 9 == 8);
            assertThat(MenuLayout.centeredRow(2, 3)).containsExactly(21, 22, 23);
            assertThat(MenuLayout.centeredRow(1, 9)).containsExactly(10, 11, 12, 13, 14, 15, 16);
        }
    }
}
