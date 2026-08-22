package de.htwsaar.stl.questplugin.skills.infrastructure.cache.autosave;

import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SkillsAutosaveTask {

    private final SkillPersistenceService skillPersistenceService;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void saveAll() {
        skillPersistenceService.saveAll();
    }
}