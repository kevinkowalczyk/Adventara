package de.htwsaar.stl.questplugin.minecraft.tracker.block.database;

import java.util.UUID;
import java.util.OptionalInt;

public interface WorldRepository {

    OptionalInt findId(UUID worldId);

    int getOrCreate(UUID worldId);
}
