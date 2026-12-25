package io.github.kevinkowalczyk.adventara.questui.bukkit.menu;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.wayfinding.WayfinderService;
import io.github.kevinkowalczyk.adventara.bukkit.wayfinding.WayfindingTarget;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestWaypointModel.Waypoint;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestWaypointModel;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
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

    public Optional<Waypoint> target(UUID player, QuestId questId) {
        return catalog.getQuest(questId).flatMap(quest -> QuestWaypointModel.of(quest,
                statuses.statusOf(player, questId).orElse(QuestStatus.LOCKED),
                progress.progressOf(player, questId), npcs::find));
    }

    public void showWay(Player player, QuestId questId) {
        target(player.getUniqueId(), questId).ifPresent(target ->
                wayfinder.startWayfinding(player, new WayfindingTarget(target.location().world(),
                        target.location().x(), target.location().z()), target.label()));
    }
}
