package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.SkillStore;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Provides in-memory access to the skills of players.
 *
 * <p>The cache stores skills per player and allows individual skills as well
 * as complete skill collections to be retrieved, updated and removed.
 * Persistence of the cached data is handled separately by the
 * {@link SkillPersistenceService}.</p>
 */
public interface SkillCache extends SkillStore {

    /**
     * Returns all skills currently cached for the given player.
     *
     * @param player the UUID of the player whose skills should be retrieved
     * @return an {@link Optional} containing the player's cached skills,
     *         or an empty {@link Optional} if no skills are cached for the player
     */
    Optional<List<Skill>> getSkills(UUID player);

    /**
     * Adds or updates a skill for the given player in the cache.
     *
     * <p>If a skill of the same {@link SkillType} already exists for the player,
     * it is replaced by the provided skill.</p>
     *
     * @param player the UUID of the player whose skill should be cached
     * @param playerSkill the skill to add or update
     */
    void saveSkill(UUID player, Skill playerSkill);

    /**
     * Stores all provided skills for the given player in the cache.
     *
     * <p>Existing cached skills for the player are replaced by the provided
     * skills.</p>
     *
     * @param player the UUID of the player whose skills should be cached
     * @param skills the skills to store, indexed by their {@link SkillType}
     */
    void putAll(UUID player, Map<SkillType, Skill> skills);

    /**
     * Returns a specific cached skill of the given player.
     *
     * @param player the UUID of the player whose skill should be retrieved
     * @param skillType the type of skill to retrieve
     * @return an {@link Optional} containing the cached skill,
     *         or an empty {@link Optional} if the player or skill is not cached
     */
    Optional<Skill> getSkill(UUID player, SkillType skillType);

    /**
     * Returns all currently cached player skills.
     *
     * <p>The returned map contains an entry for each cached player and maps
     * their UUID to their cached skills, indexed by {@link SkillType}.</p>
     *
     * @return a map containing all currently cached players and their skills
     */
    Map<UUID, Map<SkillType, Skill>> getAllCached();

    /**
     * Removes all cached skills of the given player.
     *
     * @param player the UUID of the player whose skills should be removed
     * @return the skills that were cached for the player,
     *         or an empty map if the player was not cached
     */
    Map<SkillType, Skill> remove(UUID player);

}
