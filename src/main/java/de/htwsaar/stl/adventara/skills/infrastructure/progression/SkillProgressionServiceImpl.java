package de.htwsaar.stl.adventara.skills.infrastructure.progression;

import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SkillProgressionServiceImpl implements SkillProgressionService {
    private final SkillCache skillCache;

    @Override
    public List<Skill> getSkills(UUID player) {
        List<Skill> skills = new ArrayList<>();
        for (SkillType type : SkillType.values()) {
            skillCache.getSkill(player, type).ifPresent(skills::add);
        }
        return skills;
    }

    @Override
    public int getLevel(UUID player, SkillType skillType) {
        return skillCache.getSkill(player, skillType)
                .orElseGet(() -> new Skill(skillType))
                .getAbilityLevel();
    }
}
