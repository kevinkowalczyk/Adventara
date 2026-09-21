package de.htwsaar.stl.questplugin;

import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import de.htwsaar.stl.questplugin.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

@Slf4j
@Component
@RequiredArgsConstructor
public class PluginShutdown {

    private final QuestProgressPersistenceService progressPersistenceService;
    private final QuestStatusPersistenceService statusPersistenceService;
    private final SkillPersistenceService skillPersistenceService;
    private final CampaignPersistenceService campaignPersistenceService;
    private final PlayerDiscoveryPersistenceService discoveryPersistenceService;

    @PreDestroy
    public void preDestroy() {
        log.info("Plugin Shutdown called..");
        log.info("Saving Players data..");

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

        log.info("Player data saving finished.");
    }
}
