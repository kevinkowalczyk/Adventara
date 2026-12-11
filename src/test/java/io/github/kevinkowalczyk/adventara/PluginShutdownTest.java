package io.github.kevinkowalczyk.adventara;

import static org.mockito.Mockito.*;

import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterTestSupport;
import org.junit.jupiter.api.Test;

class PluginShutdownTest {

    @Test
    void preDestroyAttemptsEveryPersistenceAreaWhenOneAreaFails() {
        // Arrange
        QuestProgressPersistenceService progressService =
                mock(QuestProgressPersistenceService.class);
        QuestStatusPersistenceService statusService =
                mock(QuestStatusPersistenceService.class);
        SkillPersistenceService skillService = mock(SkillPersistenceService.class);
        CampaignPersistenceService campaignService = mock(CampaignPersistenceService.class);
        PlayerDiscoveryPersistenceService discoveryService =
                mock(PlayerDiscoveryPersistenceService.class);
        EncounterPersistenceService encounters = mock(EncounterPersistenceService.class);
        EncounterSessionTermination runtime = EncounterTestSupport.noActiveEncounters();
        PluginShutdown shutdown = new PluginShutdown(
                progressService,
                statusService,
                skillService,
                campaignService,
                discoveryService,
                encounters,
                runtime
        );
        doThrow(new IllegalStateException("status save failed"))
                .when(statusService).saveAll();

        // Act
        shutdown.preDestroy();

        // Assert
        verify(statusService).saveAll();
        verify(progressService).saveAll();
        verify(skillService).saveAll();
        verify(campaignService).saveAll();
        verify(discoveryService).saveAll();
        var order = inOrder(runtime, encounters);
        order.verify(runtime).shutdownSessions();
        order.verify(encounters).saveAll();
    }
}
