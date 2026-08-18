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
public class SuperBreakerAbility implements SkillAbility {

    private static final Duration COOLDOWN = Duration.ofSeconds(60);
    private static final Duration ACTIVE_DURATION = Duration.ofSeconds(15);

    private final AbilityService abilityService;
    private final ActiveEffectService activeEffectService;

    @Override
    public SkillType skillType() {
        return SkillType.MINING;
    }

    @Override
    public AbilityType abilityType() {
        return AbilityType.SUPER_BREAKER;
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
        activeEffectService.activate(player, AbilityType.SUPER_BREAKER, ACTIVE_DURATION);
    }
}