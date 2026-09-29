package de.htwsaar.stl.adventara.skills.bukkit.commands;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Only works if Player is in cache.
 */
@Service
@RequiredArgsConstructor
public class AdminSkillService {

    private final EventBus eventBus;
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

        return CompletableFuture.completedFuture(null);
    }

    public CompletableFuture<List<Skill>> getSkills(UUID player) {
        Optional<List<Skill>> cachedSkills = skillCache.getSkills(player);

        return CompletableFuture.completedFuture(cachedSkills.orElse(List.of()));
    }
}