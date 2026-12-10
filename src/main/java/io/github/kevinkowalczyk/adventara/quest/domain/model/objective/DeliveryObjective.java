package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.Objects;

/** An objective completed by handing items to an NPC. */
public record DeliveryObjective(ObjectiveKey key, String title, NpcId npcId, String item, int amount)
        implements Objective {

    public DeliveryObjective {
        Objects.requireNonNull(key);
        Objects.requireNonNull(title);
        Objects.requireNonNull(npcId);
        Objects.requireNonNull(item);

        if (amount < 1) {
            throw new IllegalArgumentException("amount must be positive");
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
