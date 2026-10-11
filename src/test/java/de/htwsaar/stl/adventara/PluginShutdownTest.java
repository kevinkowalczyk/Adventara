package de.htwsaar.stl.adventara;

import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.adventara.testsupport.EncounterTestSupport;
import org.junit.jupiter.api.Test;

class PluginShutdownTest {

    @Test
    void preDestroy_ShouldAttemptEveryPersistenceArea_WhenOneAreaFails() {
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

        shutdown.preDestroy();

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
