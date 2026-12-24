package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.scoreboard.DisplaySlot;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@Disabled("MockBukkit: Objective.numberFormat and Score.customName are unimplemented in 4.117.0")
class QuestSidebarMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class Show {

        @Test
        void setsTitleAndDistinctEntriesForDuplicateLinesAndRemovesSurplusLines() {
            // Arrange
            var player = server.addPlayer();
            var sidebar = new QuestSidebar(player);
            var line = Component.text("Collect logs");

            // Act
            sidebar.show(Component.text("Quests"), List.of(line, line));

            // Assert
            var board = player.getScoreboard();
            var objective = board.getObjective(DisplaySlot.SIDEBAR);
            assertThat(PlainTextComponentSerializer.plainText().serialize(objective.displayName()))
                    .isEqualTo("Quests");
            assertThat(board.getEntries()).containsExactlyInAnyOrder(
                    "adventara_quest_line_0", "adventara_quest_line_1");
            assertThat(objective.getScore("adventara_quest_line_0").customName()).isEqualTo(line);
            assertThat(objective.getScore("adventara_quest_line_0").getScore()).isEqualTo(15);
            assertThat(objective.getScore("adventara_quest_line_1").getScore()).isEqualTo(14);

            // Act
            sidebar.show(Component.text("Next"), List.of(Component.text("Changed")));

            // Assert
            assertThat(board.getEntries()).containsExactly("adventara_quest_line_0");
            assertThat(objective.getScore("adventara_quest_line_0").customName())
                    .isEqualTo(Component.text("Changed"));
        }

        @Test
        void keepsScoreOfUnchangedLinesAndRestoresPreviousBoardOnHide() {
            // Arrange
            var player = server.addPlayer();
            var previous = player.getScoreboard();
            var sidebar = new QuestSidebar(player);
            var line = Component.text("Collect logs");
            sidebar.show(Component.text("Quests"), List.of(line));
            var score = player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)
                    .getScore("adventara_quest_line_0");
            // A sentinel detects a redundant setScore on a line whose component has not changed.
            score.setScore(7);

            // Act
            sidebar.show(Component.text("Quests"), List.of(line));

            // Assert
            assertThat(score.getScore()).isEqualTo(7);

            // Act
            sidebar.hide();

            // Assert
            assertThat(player.getScoreboard()).isSameAs(previous);
        }
    }

    @Nested
    class Hide {

        @Test
        void respectsABoardInstalledByAnotherFeature() {
            // Arrange
            var player = server.addPlayer();
            var sidebar = new QuestSidebar(player);
            sidebar.show(Component.text("Quests"), List.of(Component.text("Collect logs")));
            var replacement = server.getScoreboardManager().getNewScoreboard();
            player.setScoreboard(replacement);

            // Act
            sidebar.hide();

            // Assert
            assertThat(player.getScoreboard()).isSameAs(replacement);
        }
    }
}
