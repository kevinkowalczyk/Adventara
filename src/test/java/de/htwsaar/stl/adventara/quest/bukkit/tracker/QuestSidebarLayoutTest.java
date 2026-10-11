package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockObjective;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class QuestSidebarLayoutTest {

    private static final PlainTextComponentSerializer PLAIN_TEXT =
            PlainTextComponentSerializer.plainText();

    @Test
    void build_PrioritizesStoryAndCampaignQuestsWithinTheLineBudget() {
        QuestSidebarLayout.Header header = new QuestSidebarLayout.Header(
                Optional.of("The Ashwood Alarm"),
                Optional.of("0123456789012345678901234567890123456789"),
                Optional.of("⬈ 42 m"));
        List<QuestSidebarLayout.SidebarQuest> automatic = List.of(
                quest("defend", "Defend Ashwood", 8),
                quest("scouts", "Scouts on the Road", 8));
        List<QuestSidebarLayout.SidebarQuest> pinned = List.of(
                quest("side", "A Lumberjack's Day", 2));

        List<String> lines = textLines(QuestSidebarLayout.build(
                Optional.of(header), automatic, pinned, 15));

        assertThat(lines).hasSize(15);
        assertThat(lines).containsSubsequence("✦ The Ashwood Alarm", "⬈ 42 m");
        assertThat(lines.get(1)).startsWith("★ ").hasSize(34).endsWith("…");
        assertThat(lines.indexOf("▶ Defend Ashwood"))
                .isLessThan(lines.indexOf("▶ Scouts on the Road"));
        assertThat(lines).contains("+10 more goals", "… 1 pinned quest hidden");
        assertThat(lines).doesNotContain("▶ A Lumberjack's Day");
    }

    @Test
    void build_WhenGuidanceIsDisabledShowsManualPinsWithoutAStoryBlock() {
        List<QuestSidebarLayout.SidebarQuest> pinned = List.of(
                quest("first", "First side quest", 1),
                quest("second", "Second side quest", 1));

        List<String> lines = textLines(QuestSidebarLayout.build(
                Optional.empty(), List.of(), pinned, QuestSidebar.MAX_LINES));

        assertThat(lines).containsSubsequence(
                "▶ First side quest",
                "▸ Goal 1 (0/1)",
                "▶ Second side quest",
                "▸ Goal 1 (0/1)");
        assertThat(lines).doesNotContain("✦ The Ashwood Alarm");
    }

    @Test
    void admittedPinSurvivesStoryOverflowAndReturnsWhenStoryOutputIsDisabled() {
        Quest definition = Quest.builder().id("side").name("Side quest")
                .objectives(List.of(new BlockObjective("logs", "Gather logs",
                        BlockKey.minecraft("oak_log"), 8))).build();
        QuestPins pins = new QuestPins(QuestSidebar.MAX_LINES);
        assertThat(pins.toggle("side", Optional.of(definition), true)).isEqualTo(TrackingResult.PINNED);
        List<QuestSidebarLayout.SidebarQuest> pinned = List.of(quest("side", "Side quest", 1));
        var header = new QuestSidebarLayout.Header(Optional.of("Story"), Optional.of("Next"),
                Optional.of("⬈ 42 m"));

        List<String> crowded = textLines(QuestSidebarLayout.build(Optional.of(header),
                List.of(quest("main", "Main quest", 20)), pinned, 15));

        assertThat(crowded).contains("… 1 pinned quest hidden").doesNotContain("▶ Side quest");
        assertThat(pins.isPinned("side")).isTrue();
        assertThat(textLines(QuestSidebarLayout.build(Optional.empty(), List.of(), pinned, 15)))
                .contains("▶ Side quest");
    }

    @Test
    void mixedInputsRespectEveryBudgetAndSummarizeHiddenStoryQuests() {
        var header = new QuestSidebarLayout.Header(Optional.of("Story"), Optional.of("Next"),
                Optional.of("⬈ 42 m"));
        List<QuestSidebarLayout.SidebarQuest> automatic = java.util.stream.IntStream.range(0, 20)
                .mapToObj(index -> quest("main" + index, "Main " + index, index % 4)).toList();
        for (int budget = 1; budget <= 15; budget++) {
            assertThat(QuestSidebarLayout.build(Optional.of(header), automatic,
                    List.of(quest("side", "Side quest", 3)), budget)).hasSizeLessThanOrEqualTo(budget);
        }
        assertThat(textLines(QuestSidebarLayout.build(Optional.of(header), automatic,
                List.of(), 15))).anyMatch(line -> line.matches("\\+\\d+ more quests"));
    }

    private static QuestSidebarLayout.SidebarQuest quest(String id, String name, int objectives) {
        List<QuestSidebarLayout.SidebarObjective> values = java.util.stream.IntStream.range(0, objectives)
                .mapToObj(index -> new QuestSidebarLayout.SidebarObjective("Goal " + (index + 1), 0, 1))
                .toList();
        return new QuestSidebarLayout.SidebarQuest(id, name, values);
    }

    private static List<String> textLines(List<Component> components) {
        return components.stream().map(PLAIN_TEXT::serialize).toList();
    }
}
