package io.github.kevinkowalczyk.adventara.skills.application.port.outbound;

import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Optional;
import java.util.UUID;

/**
 * Holds the skills of loaded players. Calls are synchronous, in-memory and safe from any thread.
 * Returned skills are live objects whose mutators synchronize on the skill itself; they must not
 * leave the skills application.
 */
public interface SkillStore {
    /**
     * @param player owner of the skill
     * @param skillType skill to look up
     * @return the cached skill, or empty when the player or skill is not cached
     */
    Optional<Skill> getSkill(UUID player, SkillType skillType);

    /**
     * Returns the cached skill or atomically stores a new level-one skill for the player. A newly
     * created skill marks the player dirty.
     *
     * @param player owner of the skill
     * @param skillType skill to look up or create
     * @return the cached or newly created skill
     */
    Skill getOrCreate(UUID player, SkillType skillType);

    /**
     * Marks the player's data as changed after a skill was mutated.
     *
     * @param player owner of the mutated skill
     */
    void markDirty(UUID player);
}
