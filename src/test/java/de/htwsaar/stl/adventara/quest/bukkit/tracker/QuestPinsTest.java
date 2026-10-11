package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bukkit.gui.MenuFeedback;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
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
    void toggle_ShouldRejectQuestsThatDoNotFitTheLineBudget() {
        // 1 + 6 lines, a separator, then 1 + 6 lines = 15 lines in total.
        assertThat(pins.toggle("first", Optional.of(quest("first", 6)), true)).isEqualTo(TrackingResult.PINNED);
        assertThat(pins.toggle("second", Optional.of(quest("second", 6)), true)).isEqualTo(TrackingResult.PINNED);

        assertThat(pins.toggle("third", Optional.of(quest("third", 0)), true)).isEqualTo(TrackingResult.NO_ROOM);
        assertThat(pins.questIds()).containsExactlyInAnyOrder("first", "second");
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
                .isEqualTo("Accept Defend Ashwood before tracking it.");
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
