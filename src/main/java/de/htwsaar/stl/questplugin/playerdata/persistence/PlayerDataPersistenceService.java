package de.htwsaar.stl.questplugin.playerdata.persistence;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface PlayerDataPersistenceService {

    CompletableFuture<Void> load(UUID player);

    void saveDirtyPlayers();

    boolean save(UUID player);

    void remove(UUID player);

    void saveAndRemove(UUID player);

}