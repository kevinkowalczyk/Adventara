package de.htwsaar.stl.questplugin;

import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import de.htwsaar.stl.questplugin.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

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
        PluginShutdown shutdown = new PluginShutdown(
                progressService,
                statusService,
                skillService,
                campaignService,
                discoveryService
        );
        doThrow(new IllegalStateException("status save failed"))
                .when(statusService).saveAll();

        shutdown.preDestroy();

        verify(statusService).saveAll();
        verify(progressService).saveAll();
        verify(skillService).saveAll();
        verify(campaignService).saveAll();
        verify(discoveryService).saveAll();
    }
}
