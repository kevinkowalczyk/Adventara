package de.htwsaar.stl.adventara.skills.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.skills.domain.ability.AbilityService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityUpgrade;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.events.AbilityUpgradeEvent;
import de.htwsaar.stl.adventara.skills.domain.events.ExperienceGainEvent;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExperienceCurve;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.AbilityRegistry;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.adventara.skills.infrastructure.progression.SkillProgressionServiceImpl;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class SkillServiceUnitTest {

    @InjectMocks
    SkillProgressionServiceImpl progressionService;

    @Mock
    ExperienceCurve experienceCurve;

    @Mock
    AbilityService abilityService;

    @Mock
    SkillCache skillCache;

    @Mock
    DomainEventPublisher eventPublisher;

    @Mock
    AbilityRegistry registry;

    @Test
    void addExperience_ShouldUseExistingSkill_WhenSkillExists() {
        // Arrange
        UUID player = UUID.randomUUID();
        SkillType skillType = SkillType.MINING;

        Skill existingSkill = new Skill(skillType);

        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(10_000L);

        when(abilityService.getXpMultiplier(skillType, 1))
                .thenReturn(1.0);

        when(skillCache.getSkill(player, skillType))
                .thenReturn(Optional.of(existingSkill));

        // Act
        progressionService.addExperience(
                player,
                50,
                skillType,
                XpSource.BLOCK_BREAK
        );

        // Assert
        verify(skillCache, never())
                .saveSkill(any(), any());

        verify(skillCache).markDirty(player);
    }

    @Test
    void addExperience_ShouldCreateSkill_WhenSkillDoesNotExist() {
        // Arrange
        UUID player = UUID.randomUUID();

        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(10_000L);

        when(abilityService.getXpMultiplier(SkillType.MINING, 1))
                .thenReturn(1.0);


        when(skillCache.getSkill(player, SkillType.MINING))
                .thenReturn(Optional.empty());

        // Act
        progressionService.addExperience(player, 5, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<Skill> skillCaptor =
                ArgumentCaptor.forClass(Skill.class);


        verify(skillCache).saveSkill(
                eq(player),
                skillCaptor.capture()
        );

        Skill capturedSkill = skillCaptor.getValue();

        assertThat(capturedSkill.getSkillType()).as("the new skill should be mining").isEqualTo(SkillType.MINING);
        assertThat(capturedSkill.getCurrentExperience()).as("five XP should be stored as 500 units").isEqualTo(500L);
        assertThat(capturedSkill.getAbilityLevel()).as("five XP should not cause a level-up").isEqualTo(1);
    }

    @Test
    void addExperience_ShouldPostExperienceGainEvent_WhenGainingExperience() {
        // Arrange
        UUID player = UUID.randomUUID();

        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(10_000L);

        when(abilityService.getXpMultiplier(SkillType.MINING, 1))
                .thenReturn(1.0);

        when(skillCache.getSkill(player, SkillType.MINING))
                .thenReturn(Optional.empty());

        // Act
        progressionService.addExperience(player, 10, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<ExperienceGainEvent> eventCaptor =
                ArgumentCaptor.forClass(ExperienceGainEvent.class);


        verify(eventPublisher).publish(eventCaptor.capture());

        ExperienceGainEvent capturedEvent = eventCaptor.getValue();

        assertThat(capturedEvent.getScaledAmount()).as("events should publish awarded experience units").isEqualTo(1_000L);
        assertThat(capturedEvent.getPlayer()).as("the gain should belong to its player").isEqualTo(player);
        assertThat(capturedEvent.getSkillType()).as("the gain should identify its skill").isEqualTo(SkillType.MINING);
        assertThat(capturedEvent.getSource()).as("the gain should retain its source").isEqualTo(XpSource.BLOCK_BREAK);
    }

    @Test
    void addExperience_ShouldPostLevelUpEvent_WhenSkillLevelsUp() {
        // Arrange
        UUID player = UUID.randomUUID();

        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(10_000L);
        when(experienceCurve.xpRequiredForLevel(2)).thenReturn(15_000L);

        when(abilityService.getXpMultiplier(SkillType.MINING, 1))
                .thenReturn(1.0);

        when(skillCache.getSkill(player, SkillType.MINING))
                .thenReturn(Optional.empty());

        // Act
        progressionService.addExperience(player, 100, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<LevelUpEvent> eventCaptor =
                ArgumentCaptor.forClass(LevelUpEvent.class);

        verify(eventPublisher).publish(eventCaptor.capture());

        LevelUpEvent capturedEvent = eventCaptor.getValue();

        assertThat(capturedEvent.getOldLevel()).as("the previous level should be one").isEqualTo(1);
        assertThat(capturedEvent.getNewLevel()).as("the player should reach level two").isEqualTo(2);
        assertThat(capturedEvent.getPlayer()).as("the level-up should belong to its player").isEqualTo(player);
        assertThat(capturedEvent.getSkillType()).as("the level-up should identify mining").isEqualTo(SkillType.MINING);
    }

    @Test
    void addExperience_ShouldPreserveFractionalMultiplierGain() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(10_000L);
        when(abilityService.getXpMultiplier(SkillType.MINING, 1)).thenReturn(1.2);
        when(skillCache.getSkill(playerId, SkillType.MINING)).thenReturn(Optional.empty());

        // Act
        progressionService.addExperience(playerId, 1, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<ExperienceGainEvent> eventCaptor = ArgumentCaptor.forClass(ExperienceGainEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getScaledAmount())
                .as("one XP at 1.2x should award exactly 1.2 XP")
                .isEqualTo(120L);
    }

    @Test
    void addExperience_ShouldAccumulateFractionalGainsAcrossAwards() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Skill skill = new Skill(SkillType.MINING);
        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(10_000L);
        when(abilityService.getXpMultiplier(SkillType.MINING, 1)).thenReturn(1.2);
        when(skillCache.getSkill(playerId, SkillType.MINING)).thenReturn(Optional.of(skill));

        // Act
        progressionService.addExperience(playerId, 1, SkillType.MINING, XpSource.BLOCK_BREAK);
        progressionService.addExperience(playerId, 1, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        assertThat(skill.getCurrentExperience())
                .as("two awards of 1.2 XP should retain both fractional parts")
                .isEqualTo(240L);
    }

    @Test
    void addExperience_ShouldClampMultiplierBelowOne() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(10_000L);
        when(abilityService.getXpMultiplier(SkillType.MINING, 1)).thenReturn(0.5);
        when(skillCache.getSkill(playerId, SkillType.MINING)).thenReturn(Optional.empty());

        // Act
        progressionService.addExperience(playerId, 10, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<ExperienceGainEvent> eventCaptor = ArgumentCaptor.forClass(ExperienceGainEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getScaledAmount())
                .as("a multiplier below one should not reduce earned XP")
                .isEqualTo(1_000L);
    }

    @Test
    void addExperience_ShouldPublishAbilityUpgradeAfterLevelUp() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        AbilityUpgrade upgrade = new AbilityUpgrade(AbilityType.XP_MULTIPLIER,
                new AbilityValue(1.0), new AbilityValue(1.2));
        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(10_000L);
        when(experienceCurve.xpRequiredForLevel(2)).thenReturn(15_000L);
        when(abilityService.getXpMultiplier(SkillType.MINING, 1)).thenReturn(1.0);
        when(skillCache.getSkill(playerId, SkillType.MINING)).thenReturn(Optional.empty());
        when(registry.abilityTypesFor(SkillType.MINING)).thenReturn(Set.of(AbilityType.XP_MULTIPLIER));
        when(abilityService.getUpgrade(SkillType.MINING, AbilityType.XP_MULTIPLIER, 1, 2))
                .thenReturn(Optional.of(upgrade));

        // Act
        progressionService.addExperience(playerId, 100, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<AbilityUpgradeEvent> eventCaptor = ArgumentCaptor.forClass(AbilityUpgradeEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPlayer())
                .as("the ability upgrade should belong to the leveling player")
                .isEqualTo(playerId);
        assertThat(eventCaptor.getValue().getAbility())
                .as("the published upgrade should identify the improved ability")
                .isEqualTo(AbilityType.XP_MULTIPLIER);
    }
}
