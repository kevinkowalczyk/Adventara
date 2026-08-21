package de.htwsaar.stl.questplugin.skills.abilities.active;

import de.htwsaar.stl.questplugin.skills.abilities.AbilityService;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TreeFellerAbility implements SkillAbility {

    // TODO: Load Cooldown/ActiveDuration from Config, currently Hardcoded value
    private static final Duration COOLDOWN = Duration.ofSeconds(60);
    private static final Duration ACTIVE_DURATION = Duration.ofSeconds(15);

    private final AbilityService abilityService;
    private final ActiveEffectService activeEffectService;

    @Override
    public SkillType skillType() {
        return SkillType.WOODCUTTING;
    }

    @Override
    public AbilityType abilityType() {
        return AbilityType.TREE_FELLER;
    }

    @Override
    public Duration getCooldown() {
        return COOLDOWN;
    }

    @Override
    public Duration getActiveDuration() {
        return ACTIVE_DURATION;
    }

    @Override
    public boolean isUnlocked(int level) {
        return abilityService.getAbilityValue(skillType(), abilityType(), level)
                .map(AbilityValue::value)
                .map(v -> v > 0.0)
                .orElse(false);
    }

    @Override
    public void activate(UUID player) {
        activeEffectService.activate(player, abilityType(), ACTIVE_DURATION);
    }
}