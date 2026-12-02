package io.github.kevinkowalczyk.adventara.npc.application.model;

import java.util.Objects;

/** Immutable display and position snapshot of a configured static NPC. */
public record NpcPresentation(
        String id,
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
