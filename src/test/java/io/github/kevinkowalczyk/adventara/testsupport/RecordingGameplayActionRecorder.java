package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Captures neutral gameplay observations at the listener boundary. */
public final class RecordingGameplayActionRecorder implements GameplayActionRecorder {
    private final List<BlockBreak> blockBreaks = new ArrayList<>();
    private final List<EntityKill> entityKills = new ArrayList<>();
    private final List<ItemCraft> itemCrafts = new ArrayList<>();

    @Override
    public void recordBlockBreak(UUID player, BlockSource source) {
        blockBreaks.add(new BlockBreak(player, source));
    }

    @Override
    public void recordEntityKill(UUID player, EnemyKey source, WorldPosition position) {
        entityKills.add(new EntityKill(player, source, position));
    }

    @Override
    public void recordItemCraft(UUID player, ItemKey item, int amount) {
        itemCrafts.add(new ItemCraft(player, item, amount));
    }

    public List<BlockBreak> blockBreaks() {
        return List.copyOf(blockBreaks);
    }

    public List<EntityKill> entityKills() {
        return List.copyOf(entityKills);
    }

    public List<ItemCraft> itemCrafts() {
        return List.copyOf(itemCrafts);
    }

    public record BlockBreak(UUID player, BlockSource source) {}

    public record EntityKill(UUID player, EnemyKey source, WorldPosition position) {}

    public record ItemCraft(UUID player, ItemKey item, int amount) {}
}

