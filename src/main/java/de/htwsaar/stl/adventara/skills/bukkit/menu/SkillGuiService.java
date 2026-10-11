package de.htwsaar.stl.adventara.skills.bukkit.menu;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.AbilityRegistry;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillProgressQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SkillGuiService {

    private final SkillProgressQuery skillProgress;
    private final AbilityRegistry abilityRegistry;

    public void renderSkillMenu(SkillGuiMenu menu, UUID player) {
        menu.renderSkills(skillProgress.progressOf(player));
    }

    public void renderAbilityMenu(SkillGuiMenu menu, SkillType skillType) {
        Set<AbilityType> abilityTypes = abilityRegistry.abilityTypesFor(skillType);

        menu.renderAbilities(skillType, abilityTypes);
    }

    public void renderAbilityLevels(SkillGuiMenu menu, UUID player, SkillType skillType, AbilityType abilityType) {
        int level = skillProgress.progressOf(player, skillType).level();

        NavigableMap<Integer, AbilityValue> levels = abilityRegistry.levelsFor(skillType, abilityType);
        menu.renderAbilityLevels(abilityType, levels, level);
    }
}