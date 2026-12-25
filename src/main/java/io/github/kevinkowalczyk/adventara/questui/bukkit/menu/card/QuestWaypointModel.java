package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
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
            if (objective instanceof EntityKillObjective kill && kill.area().isPresent()) {
                var area = kill.area().orElseThrow();
                return Optional.of(new Waypoint(
                        new GuidanceLocation(area.worldName(), area.centerX(), 0, area.centerZ()),
                        area.displayName().orElse(objective.getTitle())));
            }
            if (objective instanceof DeliveryObjective delivery) {
                Optional<NpcDefinition> npc = npcs.apply(delivery.npcId());
                if (npc.isPresent()) {
                    NpcDefinition contact = npc.orElseThrow();
                    String label = contact.displayName() == null || contact.displayName().isBlank()
                            ? contact.id().value() : contact.displayName();
                    return Optional.of(new Waypoint(new GuidanceLocation(contact.world(),
                            contact.x(), contact.y(), contact.z()), label));
                }
            }
        }
        return Optional.empty();
    }
}
