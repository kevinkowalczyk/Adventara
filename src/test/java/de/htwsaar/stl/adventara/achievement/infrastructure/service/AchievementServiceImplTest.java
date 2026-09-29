package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.AchievementRequirementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.*;

class AchievementServiceImplTest {

    private static final AchievementType ACHIEVEMENT_TYPE = AchievementType.QUEST_HUNTER;
    private static final Instant UNLOCK_TIME = Instant.parse("2026-04-03T12:30:00Z");

    private AchievementCache achievementCache;
    private AchievementRegistry achievementRegistry;
    private AchievementRequirementService requirementService;
    private AchievementServiceImpl achievementService;

    @BeforeEach
    void setUp() {
        achievementCache = mock(AchievementCache.class);
        achievementRegistry = mock(AchievementRegistry.class);
        requirementService = mock(AchievementRequirementService.class);
        achievementService = new AchievementServiceImpl(
                achievementCache,
                achievementRegistry,
                requirementService,
                Clock.fixed(UNLOCK_TIME, ZoneOffset.UTC)
        );
    }

    @Test
    void getPlayerAchievement_ShouldReturnCachedAchievement() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        PlayerAchievement cached = playerAchievement(playerId);
        when(achievementCache.getPlayerAchievement(playerId, ACHIEVEMENT_TYPE))
                .thenReturn(Optional.of(cached));

        // Act
        Optional<PlayerAchievement> result = achievementService.getPlayerAchievement(playerId, ACHIEVEMENT_TYPE);

        // Assert
        assertThat(result).as("the player's cached achievement should be returned").containsSame(cached);
    }

    @Test
    void getAllAchievements_ShouldReturnOnlyPlayerAchievementsFromCache() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        PlayerAchievement cached = playerAchievement(playerId);
        when(achievementCache.getAllPlayerAchievements(playerId)).thenReturn(List.of(cached));

        // Act
        var achievements = achievementService.getAllAchievements(playerId);

        // Assert
        assertThat(achievements).as("the service should return the player's cached achievements")
                .containsExactly(cached);
    }

    @Test
    void checkRequirementsForAchievement_ShouldReturnRequirementResult() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        AchievementRequirement requirement = givenRegisteredAchievement();
        when(requirementService.isRequirementMet(playerId, requirement)).thenReturn(true);

        // Act
        boolean met = achievementService.checkRequirementsForAchievement(playerId, ACHIEVEMENT_TYPE);

        // Assert
        assertThat(met).as("a fulfilled requirement should make the achievement unlockable").isTrue();
    }

    @Test
    void checkRequirementsForAchievement_ShouldRejectUnmetRequirement() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        AchievementRequirement requirement = givenRegisteredAchievement();
        when(requirementService.isRequirementMet(playerId, requirement)).thenReturn(false);

        // Act
        boolean met = achievementService.checkRequirementsForAchievement(playerId, ACHIEVEMENT_TYPE);

        // Assert
        assertThat(met).as("an unmet requirement should block the achievement").isFalse();
    }

    @Test
    void unlockAchievement_ShouldReturnExistingAchievementWithoutSavingAgain() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        PlayerAchievement cached = playerAchievement(playerId);
        when(achievementCache.getPlayerAchievement(playerId, ACHIEVEMENT_TYPE))
                .thenReturn(Optional.of(cached));

        // Act
        PlayerAchievement result = achievementService.unlockAchievement(playerId, ACHIEVEMENT_TYPE);

        // Assert
        assertThat(result).as("repeated unlocks should return the original achievement").isSameAs(cached);
        verifyNoInteractions(achievementRegistry, requirementService);
        verify(achievementCache, never()).saveAchievement(any());
    }

    @Test
    void unlockAchievement_ShouldRejectUnmetRequirementWithoutSaving() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenRegisteredAchievement();

        // Act
        Throwable failure = catchThrowable(() -> achievementService.unlockAchievement(playerId, ACHIEVEMENT_TYPE));

        // Assert
        assertThat(failure).as("an unmet requirement should reject the unlock")
                .isInstanceOf(IllegalStateException.class);
        verify(achievementCache, never()).saveAchievement(any());
    }

    @Test
    void unlockAchievement_ShouldSaveAchievementWithInjectedTime() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        AchievementRequirement requirement = givenRegisteredAchievement();
        when(requirementService.isRequirementMet(playerId, requirement)).thenReturn(true);

        // Act
        PlayerAchievement unlocked = achievementService.unlockAchievement(playerId, ACHIEVEMENT_TYPE);

        // Assert
        assertThat(unlocked.getPlayer()).as("the achievement should belong to the unlocking player")
                .isEqualTo(playerId);
        assertThat(unlocked.getAchievementType()).as("the requested achievement should be unlocked")
                .isEqualTo(ACHIEVEMENT_TYPE);
        assertThat(unlocked.getUnlockedAt()).as("the unlock time should use the injected clock")
                .isEqualTo(LocalDateTime.ofInstant(UNLOCK_TIME, ZoneOffset.UTC));
        verify(achievementCache).saveAchievement(unlocked);
    }

    @Test
    void tryUnlockAchievement_ShouldReturnEmptyWhenRequirementIsUnmet() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenRegisteredAchievement();

        // Act
        Optional<PlayerAchievement> result = achievementService.tryUnlockAchievement(playerId, ACHIEVEMENT_TYPE);

        // Assert
        assertThat(result).as("a rejected unlock should be represented as empty").isEmpty();
        verify(achievementCache, never()).saveAchievement(any());
    }

    @Test
    void tryUnlockAchievement_ShouldReturnNewlyUnlockedAchievement() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        AchievementRequirement requirement = givenRegisteredAchievement();
        when(requirementService.isRequirementMet(playerId, requirement)).thenReturn(true);

        // Act
        Optional<PlayerAchievement> result = achievementService.tryUnlockAchievement(playerId, ACHIEVEMENT_TYPE);

        // Assert
        assertThat(result).as("a successful unlock should contain the new achievement").isPresent();
        verify(achievementCache).saveAchievement(result.orElseThrow());
    }

    @Test
    void getProgress_ShouldReturnProviderProgressForRegisteredRequirement() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        AchievementRequirement requirement = givenRegisteredAchievement();
        when(requirementService.getProgress(playerId, requirement)).thenReturn(2);

        // Act
        int progress = achievementService.getProgress(playerId, ACHIEVEMENT_TYPE);

        // Assert
        assertThat(progress).as("achievement progress should come from its requirement provider")
                .isEqualTo(2);
    }

    @Test
    void getProgress_ShouldIdentifyUnknownAchievement() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        Throwable failure = catchThrowable(() -> achievementService.getProgress(playerId, ACHIEVEMENT_TYPE));

        // Assert
        assertThat(failure).as("an unknown achievement should be identified in the error")
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(ACHIEVEMENT_TYPE.name());
        verifyNoInteractions(requirementService);
    }

    private AchievementRequirement givenRegisteredAchievement() {
        AchievementRequirement requirement = new AchievementRequirement();
        requirement.setType(AchievementRequirementType.QUEST_COMPLETED);
        requirement.setAmount(3);
        Achievement achievement = new Achievement();
        achievement.setRequirement(requirement);
        when(achievementRegistry.getAchievement(ACHIEVEMENT_TYPE)).thenReturn(Optional.of(achievement));
        return requirement;
    }

    private PlayerAchievement playerAchievement(UUID playerId) {
        return new PlayerAchievement(playerId, ACHIEVEMENT_TYPE,
                LocalDateTime.ofInstant(UNLOCK_TIME, ZoneOffset.UTC));
    }
}
