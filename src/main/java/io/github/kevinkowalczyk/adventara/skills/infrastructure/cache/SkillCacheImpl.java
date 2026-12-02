package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class SkillCacheImpl implements SkillCache {

    private final Map<UUID, Map<SkillType, Skill>> cache = new ConcurrentHashMap<>();

    private final PlayerDataCache playerDataCache;

    @Override
    public Optional<List<Skill>> getSkills(UUID player) {
        return Optional.ofNullable(cache.get(player))
                .map(skills -> skills.values().stream().toList());
    }

    @Override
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

    @Override
    public void putAll(UUID player, Map<SkillType, Skill> skills) {
        cache.put(player, new ConcurrentHashMap<>(skills));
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

    @Override
    public Map<UUID, Map<SkillType, Skill>> getAllCached() {
        Map<UUID, Map<SkillType, Skill>> snapshot = new HashMap<>();
        cache.forEach((player, skills) -> snapshot.put(player, Map.copyOf(skills)));
        return Map.copyOf(snapshot);
    }

    @Override
    public Map<SkillType, Skill> remove(UUID player) {
        Map<SkillType, Skill> removed = cache.remove(player);

        if (removed == null) {
            return Map.of();
        }

        return Map.copyOf(removed);
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }
}
