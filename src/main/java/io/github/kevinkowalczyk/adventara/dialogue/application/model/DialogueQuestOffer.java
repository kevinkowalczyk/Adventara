package io.github.kevinkowalczyk.adventara.dialogue.application.model;

import java.util.Objects;

/** Identifies a quest that a player can currently accept through an NPC conversation. */
public record DialogueQuestOffer(String npcId, String questId) {

    public DialogueQuestOffer {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(questId, "questId");
    }
}
