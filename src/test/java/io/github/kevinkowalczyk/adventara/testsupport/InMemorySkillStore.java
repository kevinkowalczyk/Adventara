package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.SkillStore;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Map-backed skill store for application tests; records dirty marks per player. */
public final class InMemorySkillStore implements SkillStore {

    private final Map<UUID, Map<SkillType, Skill>> skills = new HashMap<>();
    private final Map<UUID, Integer> dirtyMarks = new HashMap<>();

    /** Seeds a skill without marking the player dirty. */
    public void put(UUID player, Skill skill) {
        skills.computeIfAbsent(player, ignored -> new HashMap<>()).put(skill.getSkillType(), skill);
    }

    @Override
    public Optional<Skill> getSkill(UUID player, SkillType skillType) {
        return Optional.ofNullable(skills.getOrDefault(player, Map.of()).get(skillType));
    }

    @Override
    public Skill getOrCreate(UUID player, SkillType skillType) {
        Optional<Skill> existing = getSkill(player, skillType);
        if (existing.isPresent()) {
            return existing.get();
        }
        Skill created = new Skill(skillType);
        put(player, created);
        markDirty(player);
        return created;
    }

    @Override
    public void markDirty(UUID player) {
        dirtyMarks.merge(player, 1, Integer::sum);
    }

    public int dirtyMarks(UUID player) {
        return dirtyMarks.getOrDefault(player, 0);
    }
}
