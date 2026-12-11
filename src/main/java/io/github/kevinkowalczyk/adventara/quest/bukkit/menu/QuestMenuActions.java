package io.github.kevinkowalczyk.adventara.quest.bukkit.menu;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.card.QuestMenuTexts;
import io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.QuestTrackerService;
import io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.TrackedQuests;
import io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.TrackingFeedback;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/**
 * Quest clicks shared by the journal, the NPC menu and the detail view. Every action answers with
 * an action-bar message and a sound, then redraws the menu it came from. All methods must be
 * called in the player's context.
 */
@Component
@RequiredArgsConstructor
public class QuestMenuActions {

    private final DomainEventPublisher eventPublisher;
    private final QuestTrackerService trackerService;
    private final QuestStatusQuery statusQuery;
    private final QuestCatalogQuery questCatalog;
    private final MenuFeedback feedback;

    /**
     * Accepts or claims the quest: through the journal, or at the NPC whose menu is open, where a
     * locked quest is unlocked and accepted at once. Uses the same events as before the rebuild.
     */
    public void interact(Player player, QuestId questId, Optional<NpcId> npcId, AdventaraMenu menu) {
        interact(player, questId, npcId, menu::render);
    }

    /** Performs a journal interaction and then invokes the supplied refresh callback. */
    public void interact(Player player, QuestId questId, Runnable afterAction) {
        interact(player, questId, Optional.empty(), afterAction);
    }

    private void interact(
            Player player,
            QuestId questId,
            Optional<NpcId> npcId,
            Runnable afterAction
    ) {
        UUID playerId = player.getUniqueId();
        Optional<QuestStatus> before = statusQuery.statusOf(playerId, questId);
        npcId.ifPresentOrElse(
                npc -> eventPublisher.publish(new NpcInteractionEvent(playerId, questId, npc)),
                () -> eventPublisher.publish(new QuestInteractionEvent(playerId, questId)));
        Optional<QuestStatus> after = statusQuery.statusOf(playerId, questId);

        String name = questName(questId);
        if (after.equals(before)) {
            feedback.error(player, (before.filter(QuestStatus.READY::equals).isPresent()
                    ? QuestMenuTexts.NOT_CLAIMED : QuestMenuTexts.NOT_ACCEPTED).formatted(name));
        } else if (after.filter(QuestStatus.COMPLETED::equals).isPresent()) {
            feedback.success(player, QuestMenuTexts.CLAIMED.formatted(name));
        } else {
            feedback.success(player, QuestMenuTexts.ACCEPTED.formatted(name));
        }
        afterAction.run();
    }

    /** Pins or unpins the quest and redraws the menu if it is still open. */
    public void toggleTracking(Player player, QuestId questId, AdventaraMenu menu) {
        toggleTracking(player, questId, () -> {
            if (player.getOpenInventory().getTopInventory().getHolder() == menu) {
                menu.render();
            }
        });
    }

    /** Toggles tracking, shows the outcome, and invokes the supplied refresh callback. */
    public void toggleTracking(Player player, QuestId questId, Runnable afterAction) {
        trackerService.toggleTracking(player.getUniqueId(), questId, result -> {
            TrackingFeedback.show(feedback, player, result, questName(questId));
            afterAction.run();
        });
    }

    /** Must be called in the player's context. */
    public TrackedQuests trackedQuests(Player player) {
        return trackerService.trackedQuests(player.getUniqueId());
    }

    private String questName(QuestId questId) {
        return questCatalog.getQuest(questId).map(Quest::name).orElse(questId.value());
    }
}
