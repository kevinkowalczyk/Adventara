package de.htwsaar.stl.questplugin.ability.cache.autosave;

import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AbilitiesAutosaveTask {

    private final AbilityService abilityService;

    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void saveAll() {
        abilityService.saveAll();
    }
}
