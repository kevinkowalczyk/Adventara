package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestPinsTest {

    private final QuestPins pins = new QuestPins(15);

    @Nested
    class Toggle {

        @Test
        void pinsAnActiveQuestAndUnpinsItOnTheNextToggle() {
            // Arrange
            Quest quest = quest("defend", 2);

            // Act
            TrackingResult pinned = pins.toggle(QuestId.of("defend"), Optional.of(quest), true);

            // Assert
            assertThat(pinned).isEqualTo(TrackingResult.PINNED);
            assertThat(pins.isPinned(QuestId.of("defend"))).isTrue();

            // Act
            TrackingResult unpinned = pins.toggle(QuestId.of("defend"), Optional.of(quest), true);

            // Assert
            assertThat(unpinned).isEqualTo(TrackingResult.UNPINNED);
            assertThat(pins.isPinned(QuestId.of("defend"))).isFalse();
        }

        @Test
        void unpinsEvenWhenTheQuestIsNoLongerActive() {
            // Arrange
            pins.toggle(QuestId.of("defend"), Optional.of(quest("defend", 1)), true);

            // Act
            TrackingResult result = pins.toggle(QuestId.of("defend"), Optional.empty(), false);

            // Assert
            assertThat(result).isEqualTo(TrackingResult.UNPINNED);
        }

        @Test
        void rejectsInactiveAndUnknownQuests() {
            // Act
            TrackingResult inactive = pins.toggle(QuestId.of("timber"), Optional.of(quest("timber", 1)), false);
            TrackingResult unknown = pins.toggle(QuestId.of("removed"), Optional.empty(), true);

            // Assert
            assertThat(inactive).isEqualTo(TrackingResult.NOT_ACTIVE);
            assertThat(unknown).isEqualTo(TrackingResult.UNKNOWN_QUEST);
            assertThat(pins.isEmpty()).isTrue();
        }

        @Test
        void rejectsPinsThatDoNotFitByThemselves() {
            // Act
            TrackingResult first = pins.toggle(QuestId.of("first"), Optional.of(quest("first", 6)), true);
            TrackingResult second = pins.toggle(QuestId.of("second"), Optional.of(quest("second", 6)), true);
            TrackingResult third = pins.toggle(QuestId.of("third"), Optional.of(quest("third", 6)), true);

            // Assert
            assertThat(first).isEqualTo(TrackingResult.PINNED);
            assertThat(second).isEqualTo(TrackingResult.PINNED);
            assertThat(third).isEqualTo(TrackingResult.NO_ROOM);
            assertThat(pins.questIds()).containsExactlyInAnyOrder(QuestId.of("first"), QuestId.of("second"));
        }
    }

    @Nested
    class Restore {

        @Test
        void keepsStoredOrderAndSkipsUnknownFinishedAndOversizedQuests() {
            // Arrange
            var definitions = java.util.Map.of(
                    "first", quest("first", 6), "finished", quest("finished", 1),
                    "second", quest("second", 6), "third", quest("third", 6));

            // Act
            pins.restore(List.of(QuestId.of("second"), QuestId.of("removed"), QuestId.of("finished"), QuestId.of("first"), QuestId.of("third")),
                    id -> Optional.ofNullable(definitions.get(id.value())), id -> !id.equals(QuestId.of("finished")));

            // Assert
            assertThat(pins.orderedQuestIds()).containsExactly(QuestId.of("second"), QuestId.of("first"));
        }
    }

    @Nested
    class RefreshDefinitions {

        @Test
        void dropsQuestsWhoseDefinitionVanished() {
            // Arrange
            pins.toggle(QuestId.of("kept"), Optional.of(quest("kept", 1)), true);
            pins.toggle(QuestId.of("removed"), Optional.of(quest("removed", 1)), true);

            // Act
            pins.refreshDefinitions(id -> id.equals(QuestId.of("kept")) ? Optional.of(quest("kept", 2)) : Optional.empty());

            // Assert
            assertThat(pins.quests()).singleElement()
                    .satisfies(quest -> assertThat(quest.objectives()).hasSize(2));
        }
    }

    @Nested
    class Message {

        @Test
        void explainsEveryOutcome() {
            // Act
            String noRoom = TrackingFeedback.message(TrackingResult.NO_ROOM, "Defend Ashwood");
            String notActive = TrackingFeedback.message(TrackingResult.NOT_ACTIVE, "Defend Ashwood");
            String pinned = TrackingFeedback.message(TrackingResult.PINNED, "Defend Ashwood");

            // Assert
            assertThat(noRoom).isEqualTo(MenuFeedback.SIDEBAR_FULL);
            assertThat(notActive).isEqualTo("Only active or ready quests can be tracked.");
            assertThat(pinned).isEqualTo("Defend Ashwood is now tracked.");
        }
    }

    private static Quest quest(String id, int objectives) {
        List<Objective> list = IntStream.range(0, objectives)
                .<Objective>mapToObj(index -> objective(id + "_" + index))
                .toList();
        return Quest.builder().id(QuestId.of(id)).name(id).objectives(list).build();
    }

    private static Objective objective(String objectiveKey) {
        return new DeliveryObjective(ObjectiveKey.of(objectiveKey), objectiveKey, NpcId.of("miner"), "oak_log", 1);
    }
}
