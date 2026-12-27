package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** Chooses the first unfinished objective with a configured destination. */
public final class QuestWaypointModel {

    private QuestWaypointModel() {
    }

    public record Waypoint(GuidanceLocation location, String label) {
    }

    public static Optional<Waypoint> of(Quest quest, QuestStatus status,
            Map<ObjectiveKey, Integer> progress, Function<NpcId, Optional<NpcDefinition>> npcs) {
        if (status != QuestStatus.ACTIVE) {
            return Optional.empty();
        }
        for (Objective objective : quest.objectives()) {
            if (progress.getOrDefault(objective.getKey(), 0) >= objective.getAmount()) {
                continue;
            }
            Optional<Waypoint> waypoint = switch (objective) {
                case EntityKillObjective kill -> kill.area()
                        .map(area -> areaWaypoint(area, objective.getTitle()));
                case VisitLocationObjective visit -> Optional.of(areaWaypoint(visit.area(), visit.getTitle()));
                case DeliveryObjective delivery -> npcs.apply(delivery.npcId()).map(QuestWaypointModel::npcWaypoint);
                case TalkToNpcObjective talk -> npcs.apply(talk.npcId()).map(QuestWaypointModel::npcWaypoint);
                case BlockObjective ignored -> Optional.empty();
                case BlockTagObjective ignored -> Optional.empty();
                case EncounterObjective ignored -> Optional.empty();
                case CraftItemObjective ignored -> Optional.empty();
                case StructureObjective ignored -> Optional.empty();
            };
            if (waypoint.isPresent()) {
                return waypoint;
            }
        }
        return Optional.empty();
    }

    private static Waypoint areaWaypoint(QuestArea area, String fallbackLabel) {
        return new Waypoint(
                new GuidanceLocation(area.worldName(), area.centerX(), 0, area.centerZ()),
                area.displayName().orElse(fallbackLabel));
    }

    private static Waypoint npcWaypoint(NpcDefinition contact) {
        String label = contact.displayName() == null || contact.displayName().isBlank()
                ? contact.id().value() : contact.displayName();
        return new Waypoint(new GuidanceLocation(contact.world(), contact.x(), contact.y(), contact.z()), label);
    }
}
