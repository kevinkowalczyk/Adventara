package io.github.kevinkowalczyk.adventara;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.persistence.CampaignLogPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.persistence.QuestLogPersistenceService;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PluginShutdown {

    private final QuestLogPersistenceService questLogPersistenceService;
    private final SkillPersistenceService skillPersistenceService;
    private final CampaignLogPersistenceService campaignPersistenceService;
    private final PlayerDiscoveryPersistenceService discoveryPersistenceService;
    private final EncounterPersistenceService encounterPersistenceService;
    private final AchievementPersistenceService achievementPersistenceService;
    private final EncounterSessionTermination encounters;

    @PreDestroy
    public void preDestroy() {
        log.info("Plugin Shutdown called..");
        log.info("Saving Players data..");

        try {
            // Only cache-result application is awaited; entity cleanup stays on its schedulers.
            encounters.shutdownSessions().toCompletableFuture().join();
        } catch (Exception failure) {
            log.error("Failed to apply encounter outcomes before shutdown saving", failure);
        }

        try {
            questLogPersistenceService.saveAll();
        } catch (Exception e) {
            log.error("Failed to save quest logs during plugin shutdown.", e);
        }

        try {
            skillPersistenceService.saveAll();
        } catch (Exception e) {
            log.error("Failed to save skills during plugin shutdown.", e);
        }

        try {
            campaignPersistenceService.saveAll();
        } catch (Exception e) {
            log.error("Failed to save campaigns during plugin shutdown.", e);
        }

        try {
            discoveryPersistenceService.saveAll();
        } catch (Exception e) {
            log.error("Failed to save exploration discoveries during plugin shutdown.", e);
        }

        try {
            encounterPersistenceService.saveAll();
        } catch (Exception e) {
            log.error("Failed to save encounter outcomes during plugin shutdown.", e);
        }

        // Last: achievement progress comes from encounter and quest events, so it goes after the outcomes awaited above.
        try {
            achievementPersistenceService.saveAll();
        } catch (Exception e) {
            log.error("Failed to save achievements during plugin shutdown.", e);
        }

        log.info("Player data saving finished.");
    }
}
