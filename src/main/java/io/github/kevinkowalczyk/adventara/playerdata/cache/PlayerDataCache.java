package io.github.kevinkowalczyk.adventara.playerdata.cache;

import java.util.Set;
import java.util.UUID;

public interface PlayerDataCache {

    void markDirty(UUID player);

    boolean markClean(UUID player, long dirtyVersion);

    long getDirtyVersion(UUID player);

    boolean isDirty(UUID player);

    Set<UUID> getDirtyPlayers();

    void remove(UUID player);

    void clear();

}