package io.github.kevinkowalczyk.adventara.npc.application.model;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.Objects;

/** Immutable display and position snapshot of a configured static NPC. */
public record NpcPresentation(
        NpcId id,
        String name,
        String world,
        double x,
        double y,
        double z,
        double yaw
) {

    public NpcPresentation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(world, "world");
    }
}
