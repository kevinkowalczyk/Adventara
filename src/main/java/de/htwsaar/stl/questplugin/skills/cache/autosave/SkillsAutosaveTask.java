package de.htwsaar.stl.questplugin.skills.cache.autosave;

import de.htwsaar.stl.questplugin.skills.service.SkillProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SkillsAutosaveTask {

    private final SkillProgressionService skillProgressionService;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void saveAll() {
        skillProgressionService.saveAll();
    }
}
