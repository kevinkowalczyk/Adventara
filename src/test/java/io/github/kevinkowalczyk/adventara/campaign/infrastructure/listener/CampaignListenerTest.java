package io.github.kevinkowalczyk.adventara.campaign.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCompletionUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignInteractionUseCase;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CampaignListenerTest {

    private static final UUID PLAYER_ID = UUID.fromString("9fc3adf0-1585-4c74-aed2-dc48af403c0e");
    private static final CampaignId CAMPAIGN_ID = CampaignId.of("school_playtest");
    private static final QuestId QUEST = QuestId.of("VillageTrial");

    private final DomainEventSubscriptions subscriptions = mock(DomainEventSubscriptions.class);
    private final CampaignInteractionUseCase interactions = mock(CampaignInteractionUseCase.class);
    private final CampaignCompletionUseCase completions = mock(CampaignCompletionUseCase.class);
    private final CampaignListener listener = new CampaignListener(subscriptions, interactions, completions);
    private EventBus eventBus;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        new GreenrobotDomainEventSubscriptions(eventBus).register(listener);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(listener);
    }

    @Nested
    class CampaignInteraction {

        @Test
        void delegatesToTheLifecycle() {
            // Act
            eventBus.post(new CampaignInteractionEvent(PLAYER_ID, CAMPAIGN_ID));

            // Assert
            verify(interactions).interact(PLAYER_ID, CAMPAIGN_ID);
        }
    }

    @Nested
    class QuestCompleted {

        @Test
        void letsTheLifecycleCheckForAFinalCampaignQuest() {
            // Act
            eventBus.post(new QuestCompletedEvent(PLAYER_ID, QUEST));

            // Assert
            verify(completions).completeCampaignForFinalQuest(PLAYER_ID, QUEST);
        }
    }

    @Nested
    class LifecycleHooks {

        @Test
        void registersAndUnregistersTheListener() {
            // Act
            listener.registerEventHandlers();
            listener.unregisterEventHandlers();

            // Assert
            verify(subscriptions).register(listener);
            verify(subscriptions).unregister(listener);
        }
    }
}
