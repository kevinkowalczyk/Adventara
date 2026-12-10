package io.github.kevinkowalczyk.adventara.dialogue.application.model;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Objects;

/** Identifies a quest that a player can currently accept through an NPC conversation. */
public record DialogueQuestOffer(NpcId npcId, QuestId questId) {

    public DialogueQuestOffer {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(questId, "questId");
    }
}
