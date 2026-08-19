package de.htwsaar.stl.questplugin.skills.abilities.active.activation;

import de.htwsaar.stl.questplugin.skills.abilities.active.SkillAbility;
import de.htwsaar.stl.questplugin.skills.abilities.active.cooldown.CooldownService;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.service.SkillProgressionService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AbilityActivationServiceImpl implements AbilityActivationService {

    private final SkillProgressionService skillProgressionService;
    private final CooldownService cooldownService;
    private final Map<AbilityType, SkillAbility> abilities;

    public AbilityActivationServiceImpl(CooldownService cooldownService,
                                        SkillProgressionService skillProgressionService,
                                        List<SkillAbility> abilities) {
        this.cooldownService = cooldownService;
        this.skillProgressionService = skillProgressionService;
        this.abilities = abilities.stream()
                .collect(Collectors.toMap(SkillAbility::abilityType, Function.identity()));
    }

    @Override
    public ActivationResult activate(UUID player, AbilityType abilityType) {
        SkillAbility ability = abilities.get(abilityType);

        if (ability == null) {
            return ActivationResult.ABILITY_NOT_FOUND;
        }

        int level = skillProgressionService.getLevel(player, ability.skillType());

        if (!ability.isUnlocked(level)) {
            return ActivationResult.LOCKED;
        }

        if (!cooldownService.isAvailable(player, abilityType)) {
            return ActivationResult.ON_COOLDOWN;
        }

        ability.activate(player);
        cooldownService.trigger(player, abilityType, ability.getCooldown());
        return ActivationResult.ACTIVATED;
    }
}