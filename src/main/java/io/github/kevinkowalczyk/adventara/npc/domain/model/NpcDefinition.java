package io.github.kevinkowalczyk.adventara.npc.domain.model;

import java.util.List;
import java.util.Objects;

/**
 * Immutable definition of one NPC: identity, name, dialogues and where it stands.
 *
 * @param id unique NPC identity
 * @param displayName name shown for the NPC; may be blank, see the catalogue for the ID fallback
 * @param dialogueIds IDs of the dialogues this NPC can run; never null
 * @param world name of the world the NPC stands in
 * @param x block X coordinate
 * @param y block Y coordinate
 * @param z block Z coordinate
 * @param yaw facing direction in degrees
 */
public record NpcDefinition(
        NpcId id,
        String displayName,
        List<String> dialogueIds,
        String world,
        double x,
        double y,
        double z,
        double yaw
) {
    public NpcDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(world, "world");
        dialogueIds = dialogueIds == null ? List.of() : List.copyOf(dialogueIds);
    }
}
