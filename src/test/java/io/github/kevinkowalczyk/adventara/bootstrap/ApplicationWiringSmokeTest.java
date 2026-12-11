package io.github.kevinkowalczyk.adventara.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementOverviewQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCatalogQuery;
import io.github.kevinkowalczyk.adventara.delivery.application.port.inbound.QuestDeliveryUseCase;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionControl;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.StructureDiscoveryRecorder;
import io.github.kevinkowalczyk.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.NotificationCoordinator;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityActivationUseCase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/**
 * Reference wiring smoke test: starts the real component scan once (Bukkit adapters replaced by test
 * doubles in {@link TestConfig}) and only checks that the beans fit together. Behaviour is tested
 * elsewhere, without Spring. See docs/testing.md.
 */
@SpringJUnitConfig(TestConfig.class)
class ApplicationWiringSmokeTest {

    private static final List<Class<?>> INBOUND_PORTS = List.of(
            AchievementOverviewQuery.class,
            CampaignCatalogQuery.class,
            QuestDeliveryUseCase.class,
            DialogueConversationUseCase.class,
            EncounterSessionControl.class,
            StructureDiscoveryRecorder.class,
            GameplayActionRecorder.class,
            NotificationCoordinator.class,
            NpcCatalogQuery.class,
            PlayerLoginUseCase.class,
            QuestCatalogQuery.class,
            AbilityActivationUseCase.class);

    @Autowired
    private ApplicationContext context;

    @Test
    void everyFeatureExposesItsInboundPorts() {
        // Act
        List<Object> beans = INBOUND_PORTS.stream().<Object>map(context::getBean).toList();

        // Assert
        assertThat(beans).hasSameSizeAs(INBOUND_PORTS).doesNotContainNull();
    }
}
