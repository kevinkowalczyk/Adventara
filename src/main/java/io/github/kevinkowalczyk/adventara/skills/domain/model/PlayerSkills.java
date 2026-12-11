package io.github.kevinkowalczyk.adventara.skills.domain.model;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Immutable snapshot of one player's skills, indexed by skill type. */
public record PlayerSkills(UUID player, Map<SkillType, Skill> skills) {

    public PlayerSkills {
        Objects.requireNonNull(player, "player");
        skills = Map.copyOf(skills);
    }

    public static PlayerSkills empty(UUID player) {
        return new PlayerSkills(player, Map.of());
    }

    public boolean isEmpty() {
        return skills.isEmpty();
    }
}
