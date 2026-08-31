package de.htwsaar.stl.questplugin.minecraft.tracker.block.database;

import java.util.UUID;

public interface WorldRepository {

    int getOrCreate(UUID worldId);
}