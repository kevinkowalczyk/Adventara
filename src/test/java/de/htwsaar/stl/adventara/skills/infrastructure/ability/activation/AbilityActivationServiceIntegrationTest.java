package de.htwsaar.stl.adventara.skills.infrastructure.ability.activation;

import de.htwsaar.stl.adventara.TestConfig;
import de.htwsaar.stl.adventara.skills.application.port.ActiveAbilityEffectStore;
import de.htwsaar.stl.adventara.skills.domain.ability.activation.AbilityActivationService;
import de.htwsaar.stl.adventara.skills.domain.ability.activation.ActivationResult;
import de.htwsaar.stl.adventara.skills.domain.ability.cooldown.CooldownService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class AbilityActivationServiceIntegrationTest {

    @Autowired
    AbilityActivationService activationService;

    @Autowired
    SkillCache skillCache;

    @Autowired
    ActiveAbilityEffectStore activeEffectService;

    @Autowired
    CooldownService cooldownService;

    @Test
    public void activatingAbility_ShouldReturnActivated_WhenAbilityIsAvailable() {
        UUID player = UUID.randomUUID();

        Skill skill = new Skill(50, 0, SkillType.MINING);

        skillCache.saveSkill(player, skill);

        ActivationResult result = activationService.activate(player, AbilityType.SUPER_BREAKER);

        assertThat(result).isEqualTo(ActivationResult.ACTIVATED);

        assertThat(activeEffectService.isActive(
                player,
                AbilityType.SUPER_BREAKER)
        ).isTrue();

        assertThat(cooldownService.isAvailable(
                player,
                AbilityType.SUPER_BREAKER)
        ).isFalse();
    }

    @Test
    public void activatingAbility_ShouldReturnUnlocked_WhenLevelIsTooLow() {
        UUID player = UUID.randomUUID();

        Skill skill = new Skill(1, 0, SkillType.MINING);

        skillCache.saveSkill(player, skill);

        ActivationResult result = activationService.activate(player, AbilityType.SUPER_BREAKER);

        assertThat(result).isEqualTo(ActivationResult.LOCKED);

        assertThat(activeEffectService.isActive(
                player,
                AbilityType.SUPER_BREAKER)
        ).isFalse();
    }

    @Test
    public void activatingAbility_ShouldReturnOnCooldown_WhenAbilityIsOnCooldown() {
        UUID player = UUID.randomUUID();

        Skill skill = new Skill(50, 0, SkillType.MINING);

        skillCache.saveSkill(player, skill);

        activationService.activate(player, AbilityType.SUPER_BREAKER);

        ActivationResult result = activationService.activate(player, AbilityType.SUPER_BREAKER);

        assertThat(result).isEqualTo(ActivationResult.ON_COOLDOWN);

        assertThat(activeEffectService.isActive(
                player,
                AbilityType.SUPER_BREAKER)
        ).isTrue();

        assertThat(cooldownService.isAvailable(
                player,
                AbilityType.SUPER_BREAKER)
        ).isFalse();
    }

    @Test
    public void activatingAbility_ShouldReturnAbilityNotFound_WhenAbilityDoesNotExist() {
        UUID player = UUID.randomUUID();

        Skill skill = new Skill(50, 0, SkillType.COMBAT);

        skillCache.saveSkill(player, skill);

        activationService.activate(player, AbilityType.ATTACK_DAMAGE);

        ActivationResult result = activationService.activate(player, AbilityType.ATTACK_DAMAGE);

        assertThat(result).isEqualTo(ActivationResult.ABILITY_NOT_FOUND);
    }

    @Test
    public void activatingAbilities_ShouldNotOverwriteEachOther() {
        UUID player = UUID.randomUUID();

        Skill miningSkill = new Skill(50, 0, SkillType.MINING);
        Skill woodcuttingSkill = new Skill(50, 0, SkillType.WOODCUTTING);

        skillCache.saveSkill(player, miningSkill);
        skillCache.saveSkill(player, woodcuttingSkill);

        ActivationResult superBreakerResult = activationService.activate(player, AbilityType.SUPER_BREAKER);
        ActivationResult treeFellerResult = activationService.activate(player, AbilityType.TREE_FELLER);

        assertThat(superBreakerResult).isEqualTo(ActivationResult.ACTIVATED);
        assertThat(treeFellerResult).isEqualTo(ActivationResult.ACTIVATED);

        assertThat(activeEffectService.isActive(
                player,
                AbilityType.SUPER_BREAKER)
        ).isTrue();

        assertThat(activeEffectService.isActive(
                player,
                AbilityType.TREE_FELLER)
        ).isTrue();
    }
}