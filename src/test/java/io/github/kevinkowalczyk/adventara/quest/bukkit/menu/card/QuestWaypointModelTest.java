package io.github.kevinkowalczyk.adventara.quest.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.card.QuestWaypointModel.Waypoint;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class QuestWaypointModelTest {

    private final Quest quest = Quest.builder().id(QuestId.of("hunt")).name("Hunt").objectives(List.of(
            new EntityKillObjective(ObjectiveKey.of("kill"), "Hunt spiders", new EnemyKey("minecraft:spider"), 4,
                    Optional.of(new QuestArea("world", 10, -20, 8, Optional.of("Treeline")))),
            new DeliveryObjective(ObjectiveKey.of("deliver"), "Bring logs", NpcId.of("farmer"), "minecraft:oak_log", 12)))
            .build();
    private final NpcDefinition farmer = new NpcDefinition(NpcId.of("farmer"), "Farmer Elin", List.of(),
            "world", 40, 65, 80, 0);

    @Test
    void choosesFirstUnfinishedDestinationAndIgnoresHeightForAreas() {
        assertThat(QuestWaypointModel.of(quest, QuestStatus.ACTIVE, Map.of(), id -> Optional.of(farmer)))
                .contains(new Waypoint(new GuidanceLocation("world", 10, 0, -20), "Treeline"));
    }

    @Test
    void skipsCompletedObjectivesAndUsesConfiguredDeliveryContact() {
        assertThat(QuestWaypointModel.of(quest, QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("kill"), 4),
                id -> Optional.of(farmer)))
                .contains(new Waypoint(new GuidanceLocation("world", 40, 65, 80), "Farmer Elin"));
    }

    @Test
    void hasNoDestinationForMissingContactCompletedObjectivesOrInactiveQuest() {
        assertThat(QuestWaypointModel.of(quest, QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("kill"), 4),
                id -> Optional.empty())).isEmpty();
        assertThat(QuestWaypointModel.of(quest, QuestStatus.ACTIVE, Map.of(ObjectiveKey.of("kill"), 4, ObjectiveKey.of("deliver"), 12),
                id -> Optional.of(farmer))).isEmpty();
        for (QuestStatus status : QuestStatus.values()) {
            if (status != QuestStatus.ACTIVE) {
                assertThat(QuestWaypointModel.of(quest, status, Map.of(), id -> Optional.of(farmer)))
                        .isEmpty();
            }
        }
    }
}
