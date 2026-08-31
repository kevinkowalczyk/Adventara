package de.htwsaar.stl.questplugin.skills.domain.ability;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityUpgrade;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValueFormat;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class AbilityServiceImpl implements AbilityService {

    private final AbilityRegistry abilityRegistry;
    private final Random random = new Random();

    @Override
    public Optional<AbilityUpgrade> getUpgrade(SkillType skillType, AbilityType abilityType, int oldLevel, int newLevel) {

        Optional<AbilityValue> before = abilityRegistry.highestApplicableAbility(skillType, abilityType, oldLevel);
        Optional<AbilityValue> after = abilityRegistry.highestApplicableAbility(skillType, abilityType, newLevel);

        if (before.isEmpty() || after.isEmpty()) {
            return Optional.empty();
        }

        boolean improved = switch(abilityType.getDirection()) {
            case HIGHER_IS_BETTER -> after.get().value() > before.get().value();
            case LOWER_IS_BETTER -> after.get().value() < before.get().value();
        };

        if (!improved) {
            return Optional.empty();
        }

        return Optional.of(
                new AbilityUpgrade(
                        abilityType,
                        before.get(),
                        after.get()
                )
        );
    }

    @Override
    public boolean rollChance(SkillType skillType, AbilityType abilityType, int level) {
        if (abilityType.getValueFormat() != AbilityValueFormat.CHANCE_PERCENT) {
            log.warn(
                    "{} is not a percent ability!", abilityType
            );
            return false;
        }

        return abilityRegistry.highestApplicableAbility(skillType, abilityType, level)
                .map(p -> random.nextDouble() < p.value())
                .orElse(false);
    }

    @Override
    public double getXpMultiplier(SkillType skillType, int level) {
        return abilityRegistry.highestApplicableAbility(skillType, AbilityType.XP_MULTIPLIER, level)
                .map(AbilityValue::value)
                .orElse(1.0);
    }

    @Override
    public Optional<AbilityValue> getAbilityValue(SkillType skillType, AbilityType abilityType, int level) {
        return abilityRegistry.highestApplicableAbility(skillType, abilityType, level);
    }
}