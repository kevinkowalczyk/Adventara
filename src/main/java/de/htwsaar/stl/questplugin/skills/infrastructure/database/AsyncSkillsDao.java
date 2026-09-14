package de.htwsaar.stl.questplugin.skills.infrastructure.database;

import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous data access object for loading and persisting player skills.
 *
 * <p>All operations are executed asynchronously and return a
 * {@link CompletableFuture} that is completed once the underlying data
 * store operation has finished.</p>
 *
 * <p>Callers should not assume that the operation has completed when the
 * method returns. The returned {@link CompletableFuture} can be used to
 * react to completion or handle failures.</p>
 */
public interface AsyncSkillsDao {

    /**
     * Asynchronously loads all skills of the given player from the data store.
     *
     * @param player the UUID of the player whose skills should be loaded
     * @return a {@link CompletableFuture} containing a map of all skills of
     *         the player, indexed by {@link SkillType}
     */
    CompletableFuture<Map<SkillType, Skill>> getSkills(UUID player);

    /**
     * Asynchronously loads a specific skill of the given player from the
     * data store.
     *
     * @param player the UUID of the player whose skill should be loaded
     * @param skillType the type of skill to load
     * @return a {@link CompletableFuture} containing an {@link Optional}
     *         with the skill if it exists, or an empty {@link Optional}
     *         if no such skill exists
     */
    CompletableFuture<Optional<Skill>> getSkill(UUID player, SkillType skillType);

    /**
     * Asynchronously saves the given skills for the specified player to the
     * data store.
     *
     * @param player the UUID of the player whose skills should be saved
     * @param skills snapshots of the skills to persist
     * @return a {@link CompletableFuture} that completes when the skills have
     *         been successfully persisted
     */
    CompletableFuture<Void> saveSkills(UUID player, Collection<SkillSnapshot> skills);
}
