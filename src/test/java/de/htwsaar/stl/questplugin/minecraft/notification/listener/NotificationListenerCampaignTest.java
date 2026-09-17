package de.htwsaar.stl.questplugin.minecraft.notification.listener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignActivatedEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignAvailableEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.questplugin.minecraft.notification.Notification;
import de.htwsaar.stl.questplugin.minecraft.notification.NotificationManager;
import de.htwsaar.stl.questplugin.minecraft.notification.factory.NotificationFactory;
import de.htwsaar.stl.questplugin.minecraft.questmenu.RequirementDisplayNameResolver;
import de.htwsaar.stl.questplugin.quest.database.QuestsDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationListenerCampaignTest {

    private static final UUID PLAYER_ID = UUID.fromString("34272542-9234-47e7-98cc-dd6050eb6612");
    private static final String CAMPAIGN_ID = "forest_story";
    private static final String CAMPAIGN_NAME = "The Forest Story";

    @Mock
    private NotificationManager notificationManager;
    @Mock
    private NotificationFactory notificationFactory;
    @Mock
    private CampaignRepository campaignRepository;
    @Mock
    private Notification notification;
    @Mock
    private RequirementDisplayNameResolver resolver;

    private EventBus eventBus;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        NotificationListener listener = new NotificationListener(
                notificationManager,
                notificationFactory,
                campaignRepository,
                resolver,
                eventBus
        );
        listener.init();
    }

    @Test
    void campaignAvailable_ShouldEnqueueUnlockedNotificationWithDisplayName() {
        // Arrange
        givenCampaignDefinition();
        when(notificationFactory.campaignAvailable(CAMPAIGN_NAME)).thenReturn(notification);

        // Act
        eventBus.post(new CampaignAvailableEvent(PLAYER_ID, CAMPAIGN_ID));

        // Assert
        verify(notificationManager).enqueue(PLAYER_ID, notification);
    }

    @Test
    void campaignActivated_ShouldEnqueueStartedNotificationWithDisplayName() {
        // Arrange
        givenCampaignDefinition();
        when(notificationFactory.campaignActivated(CAMPAIGN_NAME)).thenReturn(notification);

        // Act
        eventBus.post(new CampaignActivatedEvent(PLAYER_ID, CAMPAIGN_ID));

        // Assert
        verify(notificationManager).enqueue(PLAYER_ID, notification);
    }

    @Test
    void campaignCompleted_ShouldEnqueueCompletedNotificationWithDisplayName() {
        // Arrange
        givenCampaignDefinition();
        when(notificationFactory.campaignCompleted(CAMPAIGN_NAME)).thenReturn(notification);

        // Act
        eventBus.post(new CampaignCompletedEvent(PLAYER_ID, CAMPAIGN_ID));

        // Assert
        verify(notificationManager).enqueue(PLAYER_ID, notification);
    }

    @Test
    void campaignNotification_ShouldUseIdWhenDefinitionIsMissing() {
        // Arrange
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.empty());
        when(notificationFactory.campaignActivated(CAMPAIGN_ID)).thenReturn(notification);

        // Act
        eventBus.post(new CampaignActivatedEvent(PLAYER_ID, CAMPAIGN_ID));

        // Assert
        verify(notificationFactory).campaignActivated(CAMPAIGN_ID);
        verify(notificationManager).enqueue(PLAYER_ID, notification);
    }

    /** Provides a configured display name so events can remain identifier-only domain messages. */
    private void givenCampaignDefinition() {
        Campaign campaign = new Campaign();
        campaign.setId(CAMPAIGN_ID);
        campaign.setName(CAMPAIGN_NAME);
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));
    }
}
