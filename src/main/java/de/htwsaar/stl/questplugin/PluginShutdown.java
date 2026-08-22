package de.htwsaar.stl.questplugin;

import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

@Component
@RequiredArgsConstructor
public class PluginShutdown {

    private final QuestProgressPersistenceService progressPersistenceService;
    private final QuestStatusPersistenceService statusPersistenceService;
    private final SkillPersistenceService skillPersistenceService;
    private final Logger logger;

    @PreDestroy
    public void preDestroy() {
        logger.info("==== Plugin Shutdown called ====");
        statusPersistenceService.saveAll();
        progressPersistenceService.saveAll();
        skillPersistenceService.saveAll();
    }
}