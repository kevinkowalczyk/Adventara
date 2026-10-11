package de.htwsaar.stl.adventara.shared.infrastructure.persistence;

import java.util.OptionalInt;
import java.util.UUID;

public interface WorldRepository {

    OptionalInt findId(UUID worldId);

    int getOrCreate(UUID worldId);
}
