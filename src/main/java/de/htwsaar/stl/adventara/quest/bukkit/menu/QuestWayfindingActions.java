package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.bukkit.wayfinding.WayfinderService;
import de.htwsaar.stl.adventara.bukkit.wayfinding.WayfindingTarget;
import de.htwsaar.stl.adventara.npc.application.port.inbound.NpcCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestWaypointModel.Waypoint;
import de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestWaypointModel;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Reads destinations for the quest detail button and starts the route in player context. */
@Component
@RequiredArgsConstructor
public class QuestWayfindingActions {

    private final QuestCatalogQuery catalog;
    private final QuestStatusQuery statuses;
    private final QuestProgressQuery progress;
    private final NpcCatalogQuery npcs;
    private final WayfinderService wayfinder;

    public Optional<Waypoint> target(UUID player, String questId) {
        return catalog.getQuest(questId).flatMap(quest -> QuestWaypointModel.of(quest,
                statuses.statusOf(player, questId).orElse(QuestStatus.LOCKED),
                progress.progressOf(player, questId), npcs::find));
    }

    public void showWay(Player player, String questId) {
        target(player.getUniqueId(), questId).ifPresent(target ->
                wayfinder.startWayfinding(player, new WayfindingTarget(target.location().world(),
                        target.location().x(), target.location().z()), target.label()));
    }
}
