package de.htwsaar.stl.adventara.skills.application.service;

import de.htwsaar.stl.adventara.skills.application.port.SkillStore;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillLevelQuery;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves skill levels from the cached skill state. */
@Service
@RequiredArgsConstructor
public class SkillLevelQueryService implements SkillLevelQuery {
    private final SkillStore skills;

    @Override
    public int levelOf(UUID player, SkillType skill) {
        return skills.getSkill(player, skill).map(Skill::getAbilityLevel).orElse(0);
    }
}
