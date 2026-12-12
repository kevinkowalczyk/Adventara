package io.github.kevinkowalczyk.adventara;

import static org.mockito.Mockito.*;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.persistence.CampaignLogPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.persistence.QuestLogPersistenceService;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterTestSupport;
import org.junit.jupiter.api.Test;

class PluginShutdownTest {

    @Test
    void preDestroyAttemptsEveryPersistenceAreaWhenOneAreaFails() {
        // Arrange
        QuestLogPersistenceService questLogService = mock(QuestLogPersistenceService.class);
        SkillPersistenceService skillService = mock(SkillPersistenceService.class);
        CampaignLogPersistenceService campaignService = mock(CampaignLogPersistenceService.class);
        PlayerDiscoveryPersistenceService discoveryService =
                mock(PlayerDiscoveryPersistenceService.class);
        EncounterPersistenceService encounters = mock(EncounterPersistenceService.class);
        AchievementPersistenceService achievements = mock(AchievementPersistenceService.class);
        EncounterSessionTermination runtime = EncounterTestSupport.noActiveEncounters();
        PluginShutdown shutdown = new PluginShutdown(
                questLogService,
                skillService,
                campaignService,
                discoveryService,
                encounters,
                achievements,
                runtime
        );
        doThrow(new IllegalStateException("quest log save failed"))
                .when(questLogService).saveAll();

        // Act
        shutdown.preDestroy();

        // Assert
        verify(questLogService).saveAll();
        verify(skillService).saveAll();
        verify(campaignService).saveAll();
        verify(discoveryService).saveAll();
        var order = inOrder(runtime, encounters, achievements);
        order.verify(runtime).shutdownSessions();
        order.verify(encounters).saveAll();
        order.verify(achievements).saveAll();
    }

    @Test
    void preDestroySavesAchievementsEvenWhenAnEarlierAreaFails() {
        // Arrange
        EncounterSessionTermination runtime = EncounterTestSupport.noActiveEncounters();
        AchievementPersistenceService achievements = mock(AchievementPersistenceService.class);
        PluginShutdown shutdown = new PluginShutdown(
                mock(QuestLogPersistenceService.class),
                mock(SkillPersistenceService.class),
                mock(CampaignLogPersistenceService.class),
                mock(PlayerDiscoveryPersistenceService.class),
                mock(EncounterPersistenceService.class),
                achievements,
                runtime
        );
        doThrow(new IllegalStateException("encounter outcomes failed"))
                .when(runtime).shutdownSessions();

        // Act
        shutdown.preDestroy();

        // Assert
        verify(achievements).saveAll();
    }
}
