package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityRegistry;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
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
    private final AbilityRegistry abilityRegistry;

    public void renderSkillMenu(SkillGuiMenu menu, UUID player) {

        Optional<List<Skill>> skills = skillCache.getSkills(player);

        Map<SkillType, Skill> skillsMap = new EnumMap<>(SkillType.class);

        skills.ifPresent(skillList -> {
            skillList.forEach(skill -> {
                skillsMap.put(skill.getSkillType(), skill);
            });
        });

        for (SkillType type : SkillType.values()) {
            skillsMap.computeIfAbsent(type, Skill::createDefault);
        }

        menu.renderSkills(skillsMap);
    }

    public void renderAbilityMenu(SkillGuiMenu menu, SkillType skillType) {
        Set<AbilityType> abilityTypes = abilityRegistry.abilityTypesFor(skillType);

        menu.renderAbilities(skillType, abilityTypes);
    }

    public void renderAbilityLevels(SkillGuiMenu menu, UUID player, SkillType skillType, AbilityType abilityType) {
        Skill skill = skillCache.getSkill(player, skillType)
                .orElseGet(() -> Skill.createDefault(skillType));

        NavigableMap<Integer, AbilityValue> levels = abilityRegistry.levelsFor(skillType, abilityType);
        menu.renderAbilityLevels(abilityType, levels, skill.getAbilityLevel());
    }
}