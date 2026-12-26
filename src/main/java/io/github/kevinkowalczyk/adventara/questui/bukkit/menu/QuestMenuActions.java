package io.github.kevinkowalczyk.adventara.questui.bukkit.menu;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardClaimQuery;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestMenuTexts;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.QuestTrackerService;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.TrackedQuests;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.TrackingFeedback;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/**
 * Quest clicks shared by the journal, the NPC menu and the detail view. Every action answers with
 * an action-bar message and a sound, then redraws the menu it came from. All methods must be
 * called in the player's context.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class QuestMenuActions {

    private final QuestInteractionUseCase interactions;
    private final QuestTrackerService trackerService;
    private final QuestStatusQuery statusQuery;
    private final QuestCatalogQuery questCatalog;
    private final RewardClaimQuery rewardClaims;
    private final MenuFeedback feedback;

    /**
     * Accepts or claims the quest: through the journal, or at the NPC whose menu is open, where a
     * locked quest is unlocked and accepted at once.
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
        apply(playerId, questId, npcId);
        Optional<QuestStatus> after = statusQuery.statusOf(playerId, questId);

        String name = questName(questId);
        if (after.equals(before)) {
            feedback.error(player, (before.filter(QuestStatus.READY::equals).isPresent()
                    ? QuestMenuTexts.NOT_CLAIMED : QuestMenuTexts.NOT_ACCEPTED).formatted(name));
        } else if (after.filter(QuestStatus.COMPLETED::equals).isPresent()) {
            if (rewardClaims.hasUndeliveredRewards(playerId, questId)) {
                feedback.error(player, QuestMenuTexts.CLAIMED_PARTLY.formatted(name));
            } else {
                feedback.success(player, QuestMenuTexts.CLAIMED.formatted(name));
            }
        } else {
            feedback.success(player, QuestMenuTexts.ACCEPTED.formatted(name));
        }
        afterAction.run();
    }

    /**
     * Runs the interaction. A failure is logged instead of reaching the inventory click, so the
     * player still gets feedback for the resulting status and the menu is redrawn.
     */
    private void apply(UUID playerId, QuestId questId, Optional<NpcId> npcId) {
        try {
            npcId.ifPresentOrElse(
                    npc -> interactions.interactAtNpc(playerId, questId, npc),
                    () -> interactions.interact(playerId, questId));
        } catch (RuntimeException exception) {
            log.error("Quest interaction failed for player {} and quest {}", playerId, questId, exception);
        }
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
