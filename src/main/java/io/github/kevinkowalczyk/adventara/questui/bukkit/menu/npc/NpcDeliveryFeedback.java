package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc;

import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
import java.util.Collection;

/** Turns delivery outcomes into one short action-bar message. */
final class NpcDeliveryFeedback {

    static final String NOTHING_OPEN = "Nothing left to deliver here.";

    /** @param success whether at least one item was delivered */
    record Message(boolean success, String text) {
    }

    private NpcDeliveryFeedback() {
    }

    static Message of(Collection<DeliveryResult> results) {
        if (results.contains(DeliveryResult.SUCCESS)) {
            return new Message(true, text(DeliveryResult.SUCCESS));
        }
        return results.stream().findFirst()
                .map(result -> new Message(false, text(result)))
                .orElse(new Message(false, NOTHING_OPEN));
    }

    static String text(DeliveryResult result) {
        return switch (result) {
            case SUCCESS -> "Items delivered.";
            case QUEST_NOT_FOUND -> "This quest is no longer available.";
            case QUEST_NOT_ACTIVE -> "Accept this quest before delivering items.";
            case OBJECTIVE_NOT_FOUND -> "This delivery is no longer needed.";
            case WRONG_NPC -> "These items belong to someone else.";
            case NOT_ENOUGH_ITEMS -> "You carry nothing to deliver.";
            case ALREADY_COMPLETED -> "You already delivered everything.";
            case PLAYER_NOT_AVAILABLE -> "Your inventory is unavailable. Try again.";
        };
    }
}
