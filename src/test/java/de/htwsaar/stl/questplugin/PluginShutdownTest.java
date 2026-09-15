package de.htwsaar.stl.questplugin;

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
        PluginShutdown shutdown = new PluginShutdown(
                progressService,
                statusService,
                skillService
        );
        doThrow(new IllegalStateException("status save failed"))
                .when(statusService).saveAll();

        shutdown.preDestroy();

        verify(statusService).saveAll();
        verify(progressService).saveAll();
        verify(skillService).saveAll();
    }
}
