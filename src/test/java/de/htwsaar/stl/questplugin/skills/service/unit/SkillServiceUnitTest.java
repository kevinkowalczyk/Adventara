package de.htwsaar.stl.questplugin.skills.service.unit;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityRegistry;
import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityService;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.model.XpSource;
import de.htwsaar.stl.questplugin.skills.domain.progression.experience.ExperienceCurve;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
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
    PlayerDataCache playerDataCache;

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
        verify(playerDataCache).markDirty(player);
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
}