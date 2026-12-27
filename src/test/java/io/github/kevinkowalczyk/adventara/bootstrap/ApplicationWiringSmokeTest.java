package io.github.kevinkowalczyk.adventara.bootstrap;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.notification.application.service.CampaignTransitionNotificationService;
import org.springframework.context.support.GenericApplicationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter.QuestPlayerLoadParticipantAdapter;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerLoadParticipant;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.adapter.CampaignPlayerLoadParticipantAdapter;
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
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/**
 * Reference wiring smoke test: starts the real component scan once (Bukkit adapters replaced by test
 * doubles in {@link TestConfig}) and only checks that the beans fit together and in which order
 * ordered collections are injected. Behaviour is tested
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

    @Autowired
    private List<PlayerLoadParticipant> loadParticipants;

    @Test
    void campaignsTakePartInTheLoginBeforeQuests() {
        // Act
        List<Class<?>> order = loadParticipants.stream().<Class<?>>map(AopUtils::getTargetClass).toList();

        // Assert
        assertThat(order).containsSubsequence(
                CampaignPlayerLoadParticipantAdapter.class, QuestPlayerLoadParticipantAdapter.class);
    }

    @Test
    void everyFeatureExposesItsInboundPorts() {
        // Act
        List<Object> beans = INBOUND_PORTS.stream().<Object>map(context::getBean).toList();

        // Assert
        assertThat(beans).hasSameSizeAs(INBOUND_PORTS).doesNotContainNull();
    }

    /** The core has no {@code @PreDestroy}; its services rely on Spring closing {@link AutoCloseable} beans. */
    @Test
    void springClosesCoreServicesWithTheContext() {
        // Arrange
        EncounterSessionService encounters = mock(EncounterSessionService.class);
        CampaignTransitionNotificationService notifications = mock(CampaignTransitionNotificationService.class);
        var closing = new GenericApplicationContext();
        closing.registerBean(EncounterSessionService.class, () -> encounters);
        closing.registerBean(CampaignTransitionNotificationService.class, () -> notifications);
        closing.refresh();

        // Act
        closing.close();

        // Assert
        verify(encounters).close();
        verify(notifications).close();
    }
}
