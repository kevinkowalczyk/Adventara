package de.htwsaar.stl.adventara.skills.infrastructure.ability;

import de.htwsaar.stl.adventara.skills.domain.ability.AbilityService;
import de.htwsaar.stl.adventara.skills.application.port.ActiveAbilityEffectStore;
import de.htwsaar.stl.adventara.skills.domain.ability.SkillAbility;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SuperBreakerAbility implements SkillAbility {

    private static final Duration ACTIVE_DURATION = Duration.ofSeconds(15);

    private final AbilityService abilityService;
    private final ActiveAbilityEffectStore activeEffectService;

    @Override
    public SkillType skillType() {
        return SkillType.MINING;
    }

    @Override
    public AbilityType abilityType() {
        return AbilityType.SUPER_BREAKER;
    }

    @Override
    public Duration getCooldown(int skillLevel) {
        return abilityService.getAbilityValue(
                        SkillType.MINING,
                        AbilityType.SUPER_BREAKER,
                        skillLevel)
                .map(AbilityValue::value)
                .filter(v -> v > 0.0)
                .map(seconds -> Duration.ofNanos(Math.round(seconds * 1_000_000_000D)))
                .orElseThrow(() -> new IllegalArgumentException(
                        "SUPER_BREAKER has no valid Cooldown at level: " + skillLevel
                ));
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
