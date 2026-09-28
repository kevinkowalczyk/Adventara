package de.htwsaar.stl.adventara.skills.service.unit;

import com.google.common.eventbus.EventBus;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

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
    EventBus eventBus;

    @Mock
    AbilityRegistry registry;

    @Test
    void addExperience_ShouldUseExistingSkill_WhenSkillExists() {
        UUID player = UUID.randomUUID();
        SkillType skillType = SkillType.MINING;

        Skill existingSkill = new Skill(skillType);

        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(100);

        when(abilityService.getXpMultiplier(skillType, 1))
                .thenReturn(1.0);

        when(skillCache.getSkill(player, skillType))
                .thenReturn(Optional.of(existingSkill));

        progressionService.addExperience(
                player,
                50,
                skillType,
                XpSource.BLOCK_BREAK
        );

        verify(skillCache, never())
                .saveSkill(any(), any());

        verify(skillCache).markDirty(player);
    }

    @Test
    void addExperience_ShouldCreateSkill_WhenSkillDoesNotExist() {
        UUID player = UUID.randomUUID();

        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(100);

        when(abilityService.getXpMultiplier(SkillType.MINING, 1))
                .thenReturn(1.0);


        when(skillCache.getSkill(player, SkillType.MINING))
                .thenReturn(Optional.empty());

        progressionService.addExperience(player, 5, SkillType.MINING, XpSource.BLOCK_BREAK);

        ArgumentCaptor<Skill> skillCaptor =
                ArgumentCaptor.forClass(Skill.class);


        verify(skillCache).saveSkill(
                eq(player),
                skillCaptor.capture()
        );

        Skill capturedSkill = skillCaptor.getValue();

        assertThat(capturedSkill.getSkillType()).isEqualTo(SkillType.MINING);
        assertThat(capturedSkill.getCurrentExperience()).isEqualTo(5);
        assertThat(capturedSkill.getAbilityLevel()).isEqualTo(1);
    }

    @Test
    void addExperience_ShouldPostExperienceGainEvent_WhenGainingExperience() {
        UUID player = UUID.randomUUID();

        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(100);

        when(abilityService.getXpMultiplier(SkillType.MINING, 1))
                .thenReturn(1.0);

        when(skillCache.getSkill(player, SkillType.MINING))
                .thenReturn(Optional.empty());

        progressionService.addExperience(player, 10, SkillType.MINING, XpSource.BLOCK_BREAK);

        ArgumentCaptor<ExperienceGainEvent> eventCaptor =
                ArgumentCaptor.forClass(ExperienceGainEvent.class);


        verify(eventBus).post(eventCaptor.capture());

        ExperienceGainEvent capturedEvent = eventCaptor.getValue();

        assertThat(capturedEvent.getAmount()).isEqualTo(10);
        assertThat(capturedEvent.getPlayer()).isEqualTo(player);
        assertThat(capturedEvent.getSkillType()).isEqualTo(SkillType.MINING);
        assertThat(capturedEvent.getSource()).isEqualTo(XpSource.BLOCK_BREAK);
    }

    @Test
    void addExperience_ShouldPostLevelUpEvent_WhenSkillLevelsUp() {
        UUID player = UUID.randomUUID();

        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(100);
        when(experienceCurve.xpRequiredForLevel(2)).thenReturn(150);

        when(abilityService.getXpMultiplier(SkillType.MINING, 1))
                .thenReturn(1.0);

        when(skillCache.getSkill(player, SkillType.MINING))
                .thenReturn(Optional.empty());

        progressionService.addExperience(player, 100, SkillType.MINING, XpSource.BLOCK_BREAK);

        ArgumentCaptor<LevelUpEvent> eventCaptor =
                ArgumentCaptor.forClass(LevelUpEvent.class);

        verify(eventBus).post(eventCaptor.capture());

        LevelUpEvent capturedEvent = eventCaptor.getValue();

        assertThat(capturedEvent.getOldLevel()).isEqualTo(1);
        assertThat(capturedEvent.getNewLevel()).isEqualTo(2);
        assertThat(capturedEvent.getPlayer()).isEqualTo(player);
        assertThat(capturedEvent.getSkillType()).isEqualTo(SkillType.MINING);
    }

    @Test
    void addExperience_ShouldApplyMultiplierAndRoundFinalAmount() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(100);
        when(abilityService.getXpMultiplier(SkillType.MINING, 1)).thenReturn(1.25);
        when(skillCache.getSkill(playerId, SkillType.MINING)).thenReturn(Optional.empty());

        // Act
        progressionService.addExperience(playerId, 10, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<ExperienceGainEvent> eventCaptor = ArgumentCaptor.forClass(ExperienceGainEvent.class);
        verify(eventBus).post(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getAmount())
                .as("the multiplied XP amount should be rounded before it is awarded")
                .isEqualTo(13);
    }

    @Test
    void addExperience_ShouldClampMultiplierBelowOne() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(100);
        when(abilityService.getXpMultiplier(SkillType.MINING, 1)).thenReturn(0.5);
        when(skillCache.getSkill(playerId, SkillType.MINING)).thenReturn(Optional.empty());

        // Act
        progressionService.addExperience(playerId, 10, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<ExperienceGainEvent> eventCaptor = ArgumentCaptor.forClass(ExperienceGainEvent.class);
        verify(eventBus).post(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getAmount())
                .as("a multiplier below one should not reduce earned XP")
                .isEqualTo(10);
    }

    @Test
    void addExperience_ShouldPublishAbilityUpgradeAfterLevelUp() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        AbilityUpgrade upgrade = new AbilityUpgrade(AbilityType.XP_MULTIPLIER,
                new AbilityValue(1.0), new AbilityValue(1.2));
        when(experienceCurve.xpRequiredForLevel(1)).thenReturn(100);
        when(experienceCurve.xpRequiredForLevel(2)).thenReturn(150);
        when(abilityService.getXpMultiplier(SkillType.MINING, 1)).thenReturn(1.0);
        when(skillCache.getSkill(playerId, SkillType.MINING)).thenReturn(Optional.empty());
        when(registry.abilityTypesFor(SkillType.MINING)).thenReturn(Set.of(AbilityType.XP_MULTIPLIER));
        when(abilityService.getUpgrade(SkillType.MINING, AbilityType.XP_MULTIPLIER, 1, 2))
                .thenReturn(Optional.of(upgrade));

        // Act
        progressionService.addExperience(playerId, 100, SkillType.MINING, XpSource.BLOCK_BREAK);

        // Assert
        ArgumentCaptor<AbilityUpgradeEvent> eventCaptor = ArgumentCaptor.forClass(AbilityUpgradeEvent.class);
        verify(eventBus).post(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPlayer())
                .as("the ability upgrade should belong to the leveling player")
                .isEqualTo(playerId);
        assertThat(eventCaptor.getValue().getAbility())
                .as("the published upgrade should identify the improved ability")
                .isEqualTo(AbilityType.XP_MULTIPLIER);
    }
}
