package de.htwsaar.stl.questplugin.minecraft.commands.abilities;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.AsyncSkillsDao;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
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

    private final EventBus eventBus;
    private final AsyncSkillsDao asyncSkillsDao;
    private final SkillCache skillCache;

    public CompletableFuture<Void> setLevel(UUID player, SkillType skillType, int level) {
        Optional<Skill> cached = skillCache.getSkill(player, skillType);

        if (cached.isPresent()) {
            Skill skill = cached.get();

            int currentLevel = skill.getAbilityLevel();

            skill.setLevel(level);
            skillCache.saveSkill(player, skill);

            if (currentLevel < level) {
                eventBus.post(new LevelUpEvent(
                        player,
                        skillType,
                        currentLevel,
                        level
                ));
            }

            return CompletableFuture.completedFuture(null);
        }

        // only gets to this if player is not in cache. This is only the case if the player is not currently on,
        // which is not supported right now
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
                        asyncSkillsDao.saveSkills(player, Set.of(skill.snapshot()))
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
