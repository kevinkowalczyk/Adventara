package de.htwsaar.stl.adventara;

import de.htwsaar.stl.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import org.junit.jupiter.api.Test;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;

import static org.mockito.Mockito.*;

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
        PluginShutdown shutdown = new PluginShutdown(
                progressService,
                statusService,
                skillService,
                campaignService,
                discoveryService,
                encounters
        );
        doThrow(new IllegalStateException("status save failed"))
                .when(statusService).saveAll();

        shutdown.preDestroy();

        verify(statusService).saveAll();
        verify(progressService).saveAll();
        verify(skillService).saveAll();
        verify(campaignService).saveAll();
        verify(discoveryService).saveAll();
        verify(encounters).saveAll();
    }
}
