package de.htwsaar.stl.questplugin;

import de.htwsaar.stl.questplugin.skills.service.SkillProgressionService;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

@Component
@RequiredArgsConstructor
public class PluginShutdown {

    private final QuestProgressService progressService;
    private final QuestStatusService statusService;
    private final SkillProgressionService skillProgressionService;
    private final Logger logger;

    @PreDestroy
    public void preDestroy() {
        logger.info("==== Plugin Shutdown called ====");
        statusService.saveAll();
        progressService.saveAll();
        skillProgressionService.saveAll();
    }
}