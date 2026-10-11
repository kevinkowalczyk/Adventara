package de.htwsaar.stl.adventara.quest.domain.events.progress;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/** One eligible block action, retaining its original identity and tag membership. */
@Getter
public class BlockBrokenEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final BlockSource source;

    public BlockBrokenEvent(UUID player, BlockSource source) {
        this.player = Objects.requireNonNull(player, "player");
        this.source = Objects.requireNonNull(source, "source");
    }

    @Override
    public String debugDescription() {
        return "source=%s, tags=%s".formatted(source.key().namespacedKey(), source.tags());
    }
}
