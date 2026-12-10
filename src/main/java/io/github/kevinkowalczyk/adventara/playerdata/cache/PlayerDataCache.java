package io.github.kevinkowalczyk.adventara.playerdata.cache;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public final class PlayerDataCache {

    private final Map<UUID, Long> dirtyPlayers = new ConcurrentHashMap<>();
    private final AtomicLong nextDirtyVersion = new AtomicLong();

    public void markDirty(UUID player) {
        long version = nextDirtyVersion.incrementAndGet();
        dirtyPlayers.merge(player, version, Long::max);
    }

    public boolean markClean(UUID player, long expectedDirtyVersion) {
        return dirtyPlayers.remove(player, expectedDirtyVersion);
    }

    public long getDirtyVersion(UUID player) {
        return dirtyPlayers.getOrDefault(player, 0L);
    }

    public boolean isDirty(UUID player) {
        return dirtyPlayers.containsKey(player);
    }

    public Set<UUID> getDirtyPlayers() {
        return Set.copyOf(dirtyPlayers.keySet());
    }

    public void remove(UUID player) {
        dirtyPlayers.remove(player);
    }

    public void clear() {
        dirtyPlayers.clear();
    }
}
