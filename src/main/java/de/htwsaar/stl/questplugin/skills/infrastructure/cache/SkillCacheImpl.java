package de.htwsaar.stl.questplugin.skills.infrastructure.cache;

import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SkillCacheImpl implements SkillCache {

    private final Map<UUID, Map<SkillType, Skill>> cache = new ConcurrentHashMap<>();

    @Override
    public Optional<List<Skill>> getSkills(UUID player) {
        return Optional.of(cache.get(player)
                .values()
                .stream()
                .toList()
        );
    }

    @Override
    public void saveSkill(UUID player, Skill playerSkill) {
        cache.computeIfAbsent(player, p -> new ConcurrentHashMap<>())
                .put(playerSkill.getSkillType(), playerSkill);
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
    public Map<UUID, Map<SkillType, Skill>> getAllCached() {
        return Map.copyOf(cache);
    }

    @Override
    public Map<SkillType, Skill> remove(UUID player) {
        Map<SkillType, Skill> removed = cache.remove(player);

        if (removed == null) {
            return Map.of();
        }

        return removed;
    }
}