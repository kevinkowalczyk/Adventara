package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignGuiControllerTest {

    private static final UUID PLAYER_ID = UUID.fromString("c5eeaebb-1e32-43d3-898f-a780d25baab0");
    private static final String RUNNING_CAMPAIGN_ID = "forest_story";
    private static final int CAMPAIGN_SLOT = 1;
    private static final int NON_SELECTABLE_SLOT = 10;
    private static final int NEXT_PAGE_SLOT = 53;

    @Mock
    private CampaignGuiManager manager;
    @Mock
    private CampaignGuiService service;
    @Mock
    private EventBus eventBus;
    @Mock
    private CampaignGuiMenu menu;

    private CampaignGuiController controller;

    @BeforeEach
    void setUp() {
        when(manager.get(PLAYER_ID)).thenReturn(Optional.of(menu));
        controller = new CampaignGuiController(manager, service, eventBus, new TestPlatformTaskScheduler());
    }

    @Test
    void handleLeftClick_ShouldPublishInteractionAndRefreshForSelectableCampaign() {
        // Arrange
        when(menu.getSelectableCampaignId(CAMPAIGN_SLOT))
                .thenReturn(Optional.of(RUNNING_CAMPAIGN_ID));
        ArgumentCaptor<CampaignInteractionEvent> eventCaptor =
                ArgumentCaptor.forClass(CampaignInteractionEvent.class);

        // Act
        controller.handleLeftClick(PLAYER_ID, menu, CAMPAIGN_SLOT);

        // Assert
        verify(eventBus).post(eventCaptor.capture());
        CampaignInteractionEvent interactionEvent = eventCaptor.getValue();
        assertThat(interactionEvent.getPlayer())
                .as("interaction event should belong to the player who clicked")
                .isEqualTo(PLAYER_ID);
        assertThat(interactionEvent.getCampaignId())
                .as("interaction event should select the campaign assigned to the slot")
                .isEqualTo(RUNNING_CAMPAIGN_ID);
        verify(service).render(menu, PLAYER_ID);
    }

    @Test
    void handleLeftClick_ShouldIgnoreCampaignWithoutSelectableSlot() {
        // Arrange
        when(menu.getSelectableCampaignId(NON_SELECTABLE_SLOT)).thenReturn(Optional.empty());

        // Act
        controller.handleLeftClick(PLAYER_ID, menu, NON_SELECTABLE_SLOT);

        // Assert
        verifyNoInteractions(eventBus, service);
        verify(menu, never()).previousPage();
        verify(menu, never()).nextPage();
    }

    @Test
    void handleLeftClick_ShouldNavigateWithoutPublishingCampaignInteraction() {
        // Arrange
        when(menu.isNextPage(NEXT_PAGE_SLOT)).thenReturn(true);

        // Act
        controller.handleLeftClick(PLAYER_ID, menu, NEXT_PAGE_SLOT);

        // Assert
        verify(menu).nextPage();
        verifyNoInteractions(eventBus, service);
    }
}
