package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import java.util.OptionalInt;

public interface WorldRepository {

    OptionalInt findId(WorldId worldId);

    int getOrCreate(WorldId worldId);
}
