package de.htwsaar.stl.questplugin.playerdata.cache;

import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PlayerDataCacheImpl implements PlayerDataCache {

    private final Set<UUID> dirtyPlayers = ConcurrentHashMap.newKeySet();

    @Override
    public void markDirty(UUID player) {
        dirtyPlayers.add(player);
    }

    @Override
    public void markClean(UUID player) {
        dirtyPlayers.remove(player);
    }

    @Override
    public boolean isDirty(UUID player) {
        return dirtyPlayers.contains(player);
    }

    @Override
    public Set<UUID> getDirtyPlayers() {
        return Set.copyOf(dirtyPlayers);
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