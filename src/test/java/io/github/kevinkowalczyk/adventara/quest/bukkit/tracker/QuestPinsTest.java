package io.github.kevinkowalczyk.adventara.quest.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class QuestPinsTest {

    private final QuestPins pins = new QuestPins(15);

    @Test
    void toggle_ShouldPinAnActiveQuestAndUnpinItOnTheNextToggle() {
        Quest quest = quest("defend", 2);

        assertThat(pins.toggle("defend", Optional.of(quest), true)).isEqualTo(TrackingResult.PINNED);
        assertThat(pins.isPinned("defend")).isTrue();

        assertThat(pins.toggle("defend", Optional.of(quest), true)).isEqualTo(TrackingResult.UNPINNED);
        assertThat(pins.isPinned("defend")).isFalse();
    }

    @Test
    void toggle_ShouldUnpinEvenWhenTheQuestIsNoLongerActive() {
        pins.toggle("defend", Optional.of(quest("defend", 1)), true);

        assertThat(pins.toggle("defend", Optional.empty(), false)).isEqualTo(TrackingResult.UNPINNED);
    }

    @Test
    void toggle_ShouldRejectInactiveAndUnknownQuests() {
        assertThat(pins.toggle("timber", Optional.of(quest("timber", 1)), false))
                .isEqualTo(TrackingResult.NOT_ACTIVE);
        assertThat(pins.toggle("removed", Optional.empty(), true))
                .isEqualTo(TrackingResult.UNKNOWN_QUEST);
        assertThat(pins.isEmpty()).isTrue();
    }

    @Test
    void toggle_ShouldRejectPinsThatDoNotFitByThemselves() {
        assertThat(pins.toggle("first", Optional.of(quest("first", 6)), true))
                .isEqualTo(TrackingResult.PINNED);
        assertThat(pins.toggle("second", Optional.of(quest("second", 6)), true))
                .isEqualTo(TrackingResult.PINNED);
        assertThat(pins.toggle("third", Optional.of(quest("third", 6)), true))
                .isEqualTo(TrackingResult.NO_ROOM);

        assertThat(pins.questIds()).containsExactlyInAnyOrder("first", "second");
    }

    @Test
    void restore_ShouldKeepStoredOrderAndSkipUnknownFinishedAndOversizedQuests() {
        var definitions = java.util.Map.of(
                "first", quest("first", 6), "finished", quest("finished", 1),
                "second", quest("second", 6), "third", quest("third", 6));

        pins.restore(List.of("second", "removed", "finished", "first", "third"),
                id -> Optional.ofNullable(definitions.get(id)), id -> !id.equals("finished"));

        assertThat(pins.orderedQuestIds()).containsExactly("second", "first");
    }

    @Test
    void refreshDefinitions_ShouldDropQuestsWhoseDefinitionVanished() {
        pins.toggle("kept", Optional.of(quest("kept", 1)), true);
        pins.toggle("removed", Optional.of(quest("removed", 1)), true);

        pins.refreshDefinitions(id -> id.equals("kept") ? Optional.of(quest("kept", 2)) : Optional.empty());

        assertThat(pins.quests()).singleElement()
                .satisfies(quest -> assertThat(quest.objectives()).hasSize(2));
    }

    @Test
    void message_ShouldExplainEveryOutcome() {
        assertThat(TrackingFeedback.message(TrackingResult.NO_ROOM, "Defend Ashwood"))
                .isEqualTo(MenuFeedback.SIDEBAR_FULL);
        assertThat(TrackingFeedback.message(TrackingResult.NOT_ACTIVE, "Defend Ashwood"))
                .isEqualTo("Only active or ready quests can be tracked.");
        assertThat(TrackingFeedback.message(TrackingResult.PINNED, "Defend Ashwood"))
                .isEqualTo("Defend Ashwood is now tracked.");
    }

    private static Quest quest(String id, int objectives) {
        List<Objective> list = IntStream.range(0, objectives)
                .<Objective>mapToObj(index -> objective(id + "_" + index))
                .toList();
        return Quest.builder().id(id).name(id).objectives(list).build();
    }

    private static Objective objective(String key) {
        return new DeliveryObjective(key, key, "miner", "oak_log", 1);
    }
}
