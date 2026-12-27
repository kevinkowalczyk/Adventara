package io.github.kevinkowalczyk.adventara.gameplay.domain.events;

import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/** One completed player crafting action carrying the item type and actual output amount taken. */
@Getter
public class ItemCraftedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final ItemKey item;
    private final int amount;

    public ItemCraftedEvent(UUID player, ItemKey item, int amount) {
        this.player = Objects.requireNonNull(player, "player");
        this.item = Objects.requireNonNull(item, "item");
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be positive");
        }
        this.amount = amount;
    }

    @Override
    public String debugDescription() {
        return "item=%s, amount=%d".formatted(item.namespacedKey(), amount);
    }
}
