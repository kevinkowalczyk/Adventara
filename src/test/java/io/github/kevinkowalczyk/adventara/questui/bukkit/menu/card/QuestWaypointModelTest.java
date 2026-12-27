package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestWaypointModel.Waypoint;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestWaypointModelTest {

    private final Quest quest = Quest.builder().id(QuestId.of("hunt")).name("Hunt").objectives(List.of(
            new EntityKillObjective(ObjectiveKey.of("kill"), "Hunt spiders", new EnemyKey("minecraft:spider"), 4,
                    Optional.of(new QuestArea("world", 10, -20, 8, Optional.of("Treeline")))),
            new DeliveryObjective(ObjectiveKey.of("deliver"), "Bring logs", NpcId.of("farmer"), "minecraft:oak_log", 12)))
            .build();
    private final NpcDefinition farmer = new NpcDefinition(NpcId.of("farmer"), "Farmer Elin", List.of(),
            "world", 40, 65, 80, 0);

    @Nested
    class Of {

        @Test
        void choosesFirstUnfinishedDestinationAndIgnoresHeightForAreas() {
            // Act
            Optional<Waypoint> waypoint = QuestWaypointModel.of(quest, QuestStatus.ACTIVE, Map.of(), id -> Optional.of(farmer));

            // Assert
            assertThat(waypoint).contains(new Waypoint(new GuidanceLocation("world", 10, 0, -20), "Treeline"));
        }

        @Test
        void skipsCompletedObjectivesAndUsesConfiguredDeliveryContact() {
            // Act
            Optional<Waypoint> waypoint = QuestWaypointModel.of(quest, QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("kill"), 4),
                    id -> Optional.of(farmer));

            // Assert
            assertThat(waypoint).contains(new Waypoint(new GuidanceLocation("world", 40, 65, 80), "Farmer Elin"));
        }

        @Test
        void hasNoDestinationForMissingContactCompletedObjectivesOrInactiveQuest() {
            // Act
            Optional<Waypoint> missingContact = QuestWaypointModel.of(quest, QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("kill"), 4),
                    id -> Optional.empty());
            Optional<Waypoint> allObjectivesDone = QuestWaypointModel.of(quest, QuestStatus.ACTIVE,
                    Map.of(ObjectiveKey.of("kill"), 4, ObjectiveKey.of("deliver"), 12),
                    id -> Optional.of(farmer));

            // Assert
            assertThat(missingContact).isEmpty();
            assertThat(allObjectivesDone).isEmpty();
            for (QuestStatus status : QuestStatus.values()) {
                if (status != QuestStatus.ACTIVE) {
                    assertThat(QuestWaypointModel.of(quest, status, Map.of(), id -> Optional.of(farmer)))
                            .isEmpty();
                }
            }
        }
        @Test
        void choosesVisitLocationAreaIgnoringHeightAndFallingBackToTitle() {
            // Arrange
            Quest named = Quest.builder().id(QuestId.of("scout_named")).name("Scout").objectives(List.of(
                    new VisitLocationObjective(ObjectiveKey.of("tower"), "Scout the Old Watchtower",
                            new QuestArea("world", 120, -340, 15, Optional.of("Old Watchtower"))))).build();
            Quest unnamed = Quest.builder().id(QuestId.of("scout_unnamed")).name("Scout").objectives(List.of(
                    new VisitLocationObjective(ObjectiveKey.of("tower"), "Scout the Old Watchtower",
                            new QuestArea("world", 120, -340, 15)))).build();

            // Act
            Optional<Waypoint> namedWaypoint = QuestWaypointModel.of(named, QuestStatus.ACTIVE, Map.of(),
                    id -> Optional.empty());
            Optional<Waypoint> unnamedWaypoint = QuestWaypointModel.of(unnamed, QuestStatus.ACTIVE, Map.of(),
                    id -> Optional.empty());
            Optional<Waypoint> doneWaypoint = QuestWaypointModel.of(named, QuestStatus.ACTIVE,
                    Map.of(ObjectiveKey.of("tower"), 1), id -> Optional.empty());

            // Assert
            assertThat(namedWaypoint).contains(
                    new Waypoint(new GuidanceLocation("world", 120, 0, -340), "Old Watchtower"));
            assertThat(unnamedWaypoint).contains(
                    new Waypoint(new GuidanceLocation("world", 120, 0, -340), "Scout the Old Watchtower"));
            assertThat(doneWaypoint).isEmpty();
        }

        @Test
        void pointsToNpcForUnfinishedTalkToNpcObjectives() {
            // Arrange
            Quest council = Quest.builder().id(QuestId.of("council")).name("Council").objectives(List.of(
                    new TalkToNpcObjective(ObjectiveKey.of("warn_elin"), "Warn Elin", NpcId.of("farmer")))).build();

            // Act
            Optional<Waypoint> open = QuestWaypointModel.of(council, QuestStatus.ACTIVE, Map.of(),
                    id -> Optional.of(farmer));
            Optional<Waypoint> done = QuestWaypointModel.of(council, QuestStatus.ACTIVE,
                    Map.of(ObjectiveKey.of("warn_elin"), 1), id -> Optional.of(farmer));
            Optional<Waypoint> missingNpc = QuestWaypointModel.of(council, QuestStatus.ACTIVE, Map.of(),
                    id -> Optional.empty());

            // Assert
            assertThat(open).contains(new Waypoint(new GuidanceLocation("world", 40, 65, 80), "Farmer Elin"));
            assertThat(done).isEmpty();
            assertThat(missingNpc).isEmpty();
        }
    }
}
