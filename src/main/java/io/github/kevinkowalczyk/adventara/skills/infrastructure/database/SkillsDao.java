package io.github.kevinkowalczyk.adventara.skills.infrastructure.database;

import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * Data access object for loading and persisting player skills.
 *
 * <p>All operations are executed synchronously and may block the calling
 * thread while accessing the underlying data store.</p>
 */
public interface SkillsDao {

    /**
     * Loads all skills of the given player from the data store.
     *
     * @param player the UUID of the player whose skills should be loaded
     * @return an immutable snapshot of all skills of the player, indexed by
     *         {@link SkillType}; empty when the player has none
     */
    PlayerSkills getSkills(UUID player);

    /**
     * Loads a specific skill of the given player from the data store.
     *
     * @param player the UUID of the player whose skill should be loaded
     * @param skillType the type of skill to load
     * @return an {@link Optional} containing the skill if it exists,
     *         or an empty {@link Optional} if no such skill exists
     */
    Optional<Skill> getSkill(UUID player, SkillType skillType);

    /**
     * Saves the given skills for the specified player to the data store.
     *
     * @param player the UUID of the player whose skills should be saved
     * @param skills a snapshot of the skills to persist
     */
    void saveSkills(UUID player, Collection<SkillSnapshot> skills);
}