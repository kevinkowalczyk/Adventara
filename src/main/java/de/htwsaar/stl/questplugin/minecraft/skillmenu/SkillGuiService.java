package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.SkillCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SkillGuiService {

    private final SkillCache skillCache;

    public void renderSkillMenu(SkillGuiMenu menu, UUID player) {

        Optional<List<Skill>> skills = skillCache.getSkills(player);

        Map<SkillType, Skill> skillsMap = new HashMap<>();

        skills.ifPresent(skillList -> {
            skillList.forEach(skill -> {
                skillsMap.put(skill.getSkillType(), skill);
            });
        });

        menu.renderSkills(skillsMap);
    }
}
