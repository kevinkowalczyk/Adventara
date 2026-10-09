package de.htwsaar.stl.adventara.quest.domain.events.progress;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/** One attributed kill with its original enemy identity and death-time position. */
@Getter
public class EntityKillEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final EnemyKey source;
    private final WorldPosition position;

    public EntityKillEvent(UUID player, EnemyKey source, WorldPosition position) {
        this.player = Objects.requireNonNull(player, "player");
        this.source = Objects.requireNonNull(source, "source");
        this.position = Objects.requireNonNull(position, "position");
    }

    @Override
    public String debugDescription() {
        return "source=%s".formatted(source.namespacedKey());
    }
}
