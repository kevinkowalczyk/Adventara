package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.SkillStore;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Provides in-memory access to the skills of players.
 *
 * <p>The cache stores skills per player and allows individual skills as well
 * as complete skill collections to be retrieved, updated and removed.
 * Persistence of the cached data is handled separately by the skill
 * persistence service.</p>
 */
@Component
@RequiredArgsConstructor
public final class SkillCache implements SkillStore {

    private final Map<UUID, Map<SkillType, Skill>> cache = new ConcurrentHashMap<>();

    private final PlayerDataCache playerDataCache;

    /**
     * Returns all skills currently cached for the given player.
     *
     * @param player the UUID of the player whose skills should be retrieved
     * @return an {@link Optional} containing the player's cached skills,
     *         or an empty {@link Optional} if no skills are cached for the player
     */
    public Optional<List<Skill>> getSkills(UUID player) {
        return Optional.ofNullable(cache.get(player))
                .map(skills -> skills.values().stream().toList());
    }

    /**
     * Adds or updates a skill for the given player in the cache.
     *
     * <p>If a skill of the same {@link SkillType} already exists for the player,
     * it is replaced by the provided skill.</p>
     *
     * @param player the UUID of the player whose skill should be cached
     * @param playerSkill the skill to add or update
     */
    public void saveSkill(UUID player, Skill playerSkill) {
        cache.compute(player, (ignored, skills) -> {
            if (skills == null) {
                skills = new ConcurrentHashMap<>();
            }
            skills.put(playerSkill.getSkillType(), playerSkill);
            return skills;
        });

        playerDataCache.markDirty(player);
    }

    /**
     * Stores all provided skills for the given player in the cache.
     *
     * <p>Existing cached skills for the player are replaced by the provided
     * skills.</p>
     *
     * @param snapshot the player and the skills to store, indexed by their {@link SkillType}
     */
    public void putAll(PlayerSkills snapshot) {
        cache.put(snapshot.player(), new ConcurrentHashMap<>(snapshot.skills()));
    }

    @Override
    public Optional<Skill> getSkill(UUID player, SkillType skillType) {
        return Optional.ofNullable(cache.getOrDefault(player, Map.of()).get(skillType));
    }

    @Override
    public Skill getOrCreate(UUID player, SkillType skillType) {
        Skill[] created = new Skill[1];
        Skill skill = cache.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>())
                .computeIfAbsent(skillType, type -> created[0] = new Skill(type));
        if (created[0] != null) {
            playerDataCache.markDirty(player);
        }
        return skill;
    }

    /**
     * Returns all currently cached player skills.
     *
     * <p>The returned list contains one snapshot per cached player.</p>
     *
     * @return an immutable list with the skills of every currently cached player
     */
    public List<PlayerSkills> getAllCached() {
        return List.copyOf(cache.entrySet().stream()
                .map(entry -> snapshotOf(entry.getKey(), entry.getValue()))
                .toList());
    }

    /**
     * Removes all cached skills of the given player.
     *
     * @param player the UUID of the player whose skills should be removed
     * @return the skills that were cached for the player,
     *         or an empty snapshot if the player was not cached
     */
    public PlayerSkills remove(UUID player) {
        return snapshotOf(player, cache.remove(player));
    }

    private static PlayerSkills snapshotOf(UUID player, Map<SkillType, Skill> skills) {
        return skills == null
                ? PlayerSkills.empty(player)
                : new PlayerSkills(player, skills);
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }
}
