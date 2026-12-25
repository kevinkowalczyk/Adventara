package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout.Header;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout.SidebarObjective;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout.SidebarQuest;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout.SidebarView;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestSidebarLayoutTest {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final Header STORY = new Header(
            Optional.of("The Ashwood Alarm"), Optional.of("Talk to Farmer Elin"), Optional.of("⬈ 42 m"));

    @Nested
    class Build {

        @Test
        void titlesTheSidebarWithTheStoryAndListsStepRouteAndQuests() {
            // Act
            SidebarView view = QuestSidebarLayout.build(Optional.of(STORY),
                    List.of(quest("defend", "Defend Ashwood", false, goal("Repel zombies", 8, 8),
                            goal("Defeat archers", 2, 4))),
                    List.of(quest("side", "A Lumberjack's Day", false, goal("Gather logs", 3, 16))), 15);

            // Assert
            assertThat(PLAIN.serialize(view.title())).isEqualTo("✦ The Ashwood Alarm");
            assertThat(text(view.lines())).containsExactly(
                    "★ Talk to Farmer Elin",
                    "  ⬈ 42 m",
                    "",
                    "Defend Ashwood",
                    " ✔ Repel zombies 8/8",
                    " ▸ Defeat archers 2/4",
                    "",
                    "A Lumberjack's Day",
                    " ▸ Gather logs 3/16");
        }

        @Test
        void collapsesReadyQuestsIntoOneClaimLine() {
            // Act
            SidebarView view = QuestSidebarLayout.build(Optional.empty(), List.of(),
                    List.of(quest("timber", "Timber for the Barricades", true, goal("Logs", 20, 20))), 15);

            // Assert
            assertThat(text(view.lines())).containsExactly("★ Timber for the Barricades", " ✔ Ready to claim");
        }

        @Test
        void usesANeutralTitleWithoutStory() {
            // Act
            SidebarView view = QuestSidebarLayout.build(Optional.empty(), List.of(),
                    List.of(quest("side", "Side", false, goal("Goal", 0, 1))), 15);

            // Assert
            assertThat(PLAIN.serialize(view.title())).isEqualTo("✦ Tracked quests");
            assertThat(text(view.lines())).doesNotContain("★ Talk to Farmer Elin");
        }

        @Test
        void hidesTheSidebarWhenNothingIsShown() {
            // Act
            SidebarView view = QuestSidebarLayout.build(Optional.empty(), List.of(), List.of(), 15);

            // Assert
            assertThat(view.lines()).isEmpty();
        }

        @Test
        void capsGoalsEvenlySoEveryQuestStaysVisible() {
            // Act
            SidebarView view = QuestSidebarLayout.build(Optional.of(STORY),
                    List.of(quest("defend", "Defend Ashwood", false, goals(8)),
                            quest("scouts", "Scouts on the Road", false, goals(8))),
                    List.of(quest("side", "A Lumberjack's Day", false, goals(2))), 15);

            // Assert
            assertThat(text(view.lines())).containsExactly(
                    "★ Talk to Farmer Elin",
                    "  ⬈ 42 m",
                    "",
                    "Defend Ashwood",
                    " ▸ Goal 1 0/1",
                    " +7 more goals",
                    "",
                    "Scouts on the Road",
                    " ▸ Goal 1 0/1",
                    " +7 more goals",
                    "",
                    "A Lumberjack's Day",
                    " ▸ Goal 1 0/1",
                    " +1 more goal");
        }

        @Test
        void summarizesQuestsWithoutRoomForASingleGoal() {
            // Arrange
            List<SidebarQuest> story = IntStream.range(0, 8)
                    .mapToObj(index -> quest("q" + index, "Quest " + index, false, goals(2)))
                    .toList();

            // Act
            SidebarView view = QuestSidebarLayout.build(Optional.of(STORY), story, List.of(), 15);
            List<String> lines = text(view.lines());

            // Assert
            assertThat(lines).hasSizeLessThanOrEqualTo(15).contains("Quest 0", " +2 more goals")
                    .anyMatch(line -> line.matches("\\+\\d+ more quests"));
        }

        @Test
        void neverExceedsTheBudget() {
            // Arrange
            List<SidebarQuest> story = IntStream.range(0, 20)
                    .mapToObj(index -> quest("main" + index, "Main " + index, index % 5 == 0, goals(index % 4)))
                    .toList();

            for (int budget = 1; budget <= 15; budget++) {
                // Act
                SidebarView view = QuestSidebarLayout.build(Optional.of(STORY), story,
                        List.of(quest("side", "Side", false, goals(3))), budget);

                // Assert
                assertThat(view.lines()).hasSizeLessThanOrEqualTo(budget);
            }
        }

        @Test
        void shortensLongNamesAndGoals() {
            // Act
            SidebarView view = QuestSidebarLayout.build(Optional.empty(), List.of(), List.of(quest("long",
                    "The Extremely Long Quest Name of Ashwood", false,
                    goal("Defeat every single raider of the banner", 1, 10))), 15);

            // Assert
            assertThat(text(view.lines())).containsExactly(
                    "The Extremely Long Quest…", " ▸ Defeat every single r… 1/10");
        }
    }

    private static SidebarQuest quest(String id, String name, boolean ready, SidebarObjective... goals) {
        return new SidebarQuest(QuestId.of(id), name, ready, List.of(goals));
    }

    private static SidebarObjective[] goals(int count) {
        return IntStream.range(0, count).mapToObj(index -> goal("Goal " + (index + 1), 0, 1))
                .toArray(SidebarObjective[]::new);
    }

    private static SidebarObjective goal(String title, int current, int required) {
        return new SidebarObjective(title, current, required);
    }

    private static List<String> text(List<Component> components) {
        return components.stream().map(PLAIN::serialize).toList();
    }
}
