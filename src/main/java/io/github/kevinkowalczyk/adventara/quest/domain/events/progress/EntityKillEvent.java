package io.github.kevinkowalczyk.adventara.quest.domain.events.progress;

import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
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
