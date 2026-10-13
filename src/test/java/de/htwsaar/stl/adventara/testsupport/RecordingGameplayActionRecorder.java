package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Captures neutral gameplay observations at the listener boundary. */
public final class RecordingGameplayActionRecorder implements GameplayActionRecorder {
    private final List<BlockBreak> blockBreaks = new ArrayList<>();
    private final List<EntityKill> entityKills = new ArrayList<>();

    @Override
    public void recordBlockBreak(UUID player, BlockSource source) {
        blockBreaks.add(new BlockBreak(player, source));
    }

    @Override
    public void recordEntityKill(UUID player, EnemyKey source, WorldPosition position) {
        entityKills.add(new EntityKill(player, source, position));
    }

    public List<BlockBreak> blockBreaks() {
        return List.copyOf(blockBreaks);
    }

    public List<EntityKill> entityKills() {
        return List.copyOf(entityKills);
    }

    public record BlockBreak(UUID player, BlockSource source) {}

    public record EntityKill(UUID player, EnemyKey source, WorldPosition position) {}
}

