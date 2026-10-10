package de.htwsaar.stl.adventara.skills.bukkit.commands;

import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Only works if Player is in cache.
 */
@Service
@RequiredArgsConstructor
public class AdminSkillService {

    private final DomainEventPublisher eventPublisher;
    private final SkillCache skillCache;

    public CompletableFuture<Void> setLevel(UUID player, SkillType skillType, int level) {
        Skill skill = skillCache.getSkill(player, skillType).orElseGet(() -> new Skill(skillType));

        int currentLevel = skill.getAbilityLevel();

        skill.setLevel(level);
        skillCache.saveSkill(player, skill);

        if (currentLevel < level) {
            eventPublisher.publish(new LevelUpEvent(
                    player,
                    skillType,
                    currentLevel,
                    level
            ));
        }

        return CompletableFuture.completedFuture(null);
    }

    public CompletableFuture<List<Skill>> getSkills(UUID player) {
        Optional<List<Skill>> cachedSkills = skillCache.getSkills(player);

        return CompletableFuture.completedFuture(cachedSkills.orElse(List.of()));
    }
}
