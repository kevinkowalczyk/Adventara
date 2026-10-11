package de.htwsaar.stl.adventara;

import de.htwsaar.stl.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PluginShutdown {

    private final QuestProgressPersistenceService progressPersistenceService;
    private final QuestStatusPersistenceService statusPersistenceService;
    private final SkillPersistenceService skillPersistenceService;
    private final CampaignPersistenceService campaignPersistenceService;
    private final PlayerDiscoveryPersistenceService discoveryPersistenceService;
    private final EncounterPersistenceService encounterPersistenceService;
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
            statusPersistenceService.saveAll();
        } catch (Exception e) {
            log.error("Failed to save quest statuses during plugin shutdown", e);
        }

        try {
            progressPersistenceService.saveAll();
        } catch (Exception e) {
            log.error("Failed to save quest progress during plugin shutdown.", e);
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

        log.info("Player data saving finished.");
    }
}
