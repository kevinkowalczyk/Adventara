package io.github.kevinkowalczyk.adventara.skills.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationResult;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AbilityActivationIntegrationTest {

    private final SkillsTestFixture fixture = new SkillsTestFixture();

    @Nested
    class Activate {

        @Test
        void returnsActivatedWhenTheAbilityIsAvailable() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(50, 0, SkillType.MINING));

            // Act
            ActivationResult result = fixture.abilityActivation.activate(player, AbilityType.SUPER_BREAKER).result();

            // Assert
            assertThat(result).isEqualTo(ActivationResult.ACTIVATED);
            assertThat(fixture.activeEffects.isActive(player, AbilityType.SUPER_BREAKER)).isTrue();
            assertThat(fixture.cooldowns.isAvailable(player, AbilityType.SUPER_BREAKER)).isFalse();
        }

        @Test
        void returnsLockedWhenTheLevelIsTooLow() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(1, 0, SkillType.MINING));

            // Act
            ActivationResult result = fixture.abilityActivation.activate(player, AbilityType.SUPER_BREAKER).result();

            // Assert
            assertThat(result).isEqualTo(ActivationResult.LOCKED);
            assertThat(fixture.activeEffects.isActive(player, AbilityType.SUPER_BREAKER)).isFalse();
        }

        @Test
        void returnsOnCooldownWhenTheAbilityIsStillCoolingDown() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(50, 0, SkillType.MINING));
            fixture.abilityActivation.activate(player, AbilityType.SUPER_BREAKER).result();

            // Act
            ActivationResult result = fixture.abilityActivation.activate(player, AbilityType.SUPER_BREAKER).result();

            // Assert
            assertThat(result).isEqualTo(ActivationResult.ON_COOLDOWN);
            assertThat(fixture.activeEffects.isActive(player, AbilityType.SUPER_BREAKER)).isTrue();
            assertThat(fixture.cooldowns.isAvailable(player, AbilityType.SUPER_BREAKER)).isFalse();
        }

        @Test
        void returnsAbilityNotFoundWhenTheAbilityDoesNotExist() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(50, 0, SkillType.COMBAT));
            fixture.abilityActivation.activate(player, AbilityType.ATTACK_DAMAGE).result();

            // Act
            ActivationResult result = fixture.abilityActivation.activate(player, AbilityType.ATTACK_DAMAGE).result();

            // Assert
            assertThat(result).isEqualTo(ActivationResult.ABILITY_NOT_FOUND);
        }

        @Test
        void keepsSeparateAbilitiesActiveAtTheSameTime() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(50, 0, SkillType.MINING));
            fixture.skillCache.saveSkill(player, new Skill(50, 0, SkillType.WOODCUTTING));

            // Act
            ActivationResult superBreakerResult =
                    fixture.abilityActivation.activate(player, AbilityType.SUPER_BREAKER).result();
            ActivationResult treeFellerResult =
                    fixture.abilityActivation.activate(player, AbilityType.TREE_FELLER).result();

            // Assert
            assertThat(superBreakerResult).isEqualTo(ActivationResult.ACTIVATED);
            assertThat(treeFellerResult).isEqualTo(ActivationResult.ACTIVATED);
            assertThat(fixture.activeEffects.isActive(player, AbilityType.SUPER_BREAKER)).isTrue();
            assertThat(fixture.activeEffects.isActive(player, AbilityType.TREE_FELLER)).isTrue();
        }
    }
}
