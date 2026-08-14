package de.htwsaar.stl.questplugin.minecraft.commands.abilities;

import de.htwsaar.stl.questplugin.skills.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.database.AsyncSkillsDao;
import de.htwsaar.stl.questplugin.skills.model.Skill;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * If player is not in Cache, we search for him in the database.
 */
@Service
@RequiredArgsConstructor
public class AdminSkillService {

    private final AsyncSkillsDao asyncSkillsDao;
    private final SkillCache skillCache;

    public CompletableFuture<Void> setLevel(UUID player, SkillType skillType, int level) {
        Optional<Skill> cached = skillCache.getSkill(player, skillType);

        if (cached.isPresent()) {
            Skill skill = cached.get();
            skill.setLevel(level);

            return CompletableFuture.completedFuture(null);
        }

        return asyncSkillsDao.getSkill(player, skillType)
                .thenApply(optional ->
                        optional.orElseGet(() -> new Skill(skillType))
                )
                .thenApply(skill -> {
                    skill.setLevel(level);
                    skillCache.saveSkill(player, skill);
                    return skill;
                })
                .thenCompose(skill ->
                        asyncSkillsDao.saveSkills(player, Set.of(skill))
                );
    }

    public CompletableFuture<List<Skill>> getSkills(UUID player) {
        Optional<List<Skill>> cachedSkills = skillCache.getSkills(player);

        return cachedSkills.map(CompletableFuture::completedFuture).orElseGet(() -> asyncSkillsDao.getSkills(player)
                .thenApply(skills -> {
                    List<Skill> result = new ArrayList<>(skills.values());

                    skillCache.putAll(player, skills);

                    return result;
                }));
    }
}