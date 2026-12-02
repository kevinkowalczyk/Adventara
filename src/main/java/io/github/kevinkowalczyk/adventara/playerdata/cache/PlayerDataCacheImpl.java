package io.github.kevinkowalczyk.adventara.playerdata.cache;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class PlayerDataCacheImpl implements PlayerDataCache {

    private final Map<UUID, Long> dirtyPlayers = new ConcurrentHashMap<>();
    private final AtomicLong nextDirtyVersion = new AtomicLong();

    @Override
    public void markDirty(UUID player) {
        long version = nextDirtyVersion.incrementAndGet();
        dirtyPlayers.merge(player, version, Long::max);
    }

    @Override
    public boolean markClean(UUID player, long expectedDirtyVersion) {
        return dirtyPlayers.remove(player, expectedDirtyVersion);
    }

    @Override
    public long getDirtyVersion(UUID player) {
        return dirtyPlayers.getOrDefault(player, 0L);
    }

    @Override
    public boolean isDirty(UUID player) {
        return dirtyPlayers.containsKey(player);
    }

    @Override
    public Set<UUID> getDirtyPlayers() {
        return Set.copyOf(dirtyPlayers.keySet());
    }

    @Override
    public void remove(UUID player) {
        dirtyPlayers.remove(player);
    }

    @Override
    public void clear() {
        dirtyPlayers.clear();
    }
}
