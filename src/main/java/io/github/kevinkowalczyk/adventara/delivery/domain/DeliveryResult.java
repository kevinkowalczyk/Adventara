package io.github.kevinkowalczyk.adventara.delivery.domain;

public enum DeliveryResult {
    SUCCESS,
    QUEST_NOT_FOUND,
    QUEST_NOT_ACTIVE,
    OBJECTIVE_NOT_FOUND,
    WRONG_NPC,
    NOT_ENOUGH_ITEMS,
    ALREADY_COMPLETED,
    PLAYER_NOT_AVAILABLE
}