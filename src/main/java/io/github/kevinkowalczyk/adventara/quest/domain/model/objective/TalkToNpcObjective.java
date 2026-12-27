package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.Objects;

/** A validated objective for speaking with one configured NPC after accepting the quest. */
public record TalkToNpcObjective(ObjectiveKey key, String title, NpcId npcId, int amount)
        implements Objective {

    public TalkToNpcObjective(ObjectiveKey key, String title, NpcId npcId) {
        this(key, title, npcId, 1);
    }

    public TalkToNpcObjective {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(npcId, "npcId");
        if (amount != 1) {
            throw new IllegalArgumentException("amount must be 1 for TALK_TO_NPC");
        }
    }

    @Override
    public ObjectiveKey getKey() {
        return key;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public int getAmount() {
        return amount;
    }
}
