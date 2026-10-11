package de.htwsaar.stl.adventara.quest.bukkit.menu;

import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.QuestTrackerService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestGuiControllerTest {

    private static final UUID PLAYER_ID = UUID.fromString("91f2d98d-e9eb-41fb-a599-c5d2c5fdc21e");
    private static final int SCOPE_FILTER_SLOT = 48;

    @Mock
    private DomainEventPublisher eventPublisher;
    @Mock
    private QuestGuiManager manager;
    @Mock
    private QuestGuiService service;
    @Mock
    private QuestTrackerService trackerService;
    @Mock
    private QuestGuiMenu menu;

    private QuestGuiController controller;

    @BeforeEach
    void setUp() {
        controller = new QuestGuiController(
                eventPublisher, manager, service, trackerService, new TestPlatformTaskScheduler());
    }

    @Test
    void handleLeftClick_ShouldAdvanceScopeFilterAndRenderMenu() {
        // Arrange
        givenOpenScopeFilter();

        // Act
        controller.handleLeftClick(PLAYER_ID, menu, SCOPE_FILTER_SLOT);

        // Assert
        verify(menu).forwardScopeFilter();
        verify(service).renderMenu(menu, PLAYER_ID);
        verifyNoInteractions(eventPublisher, trackerService);
    }

    @Test
    void handleRightClick_ShouldReverseScopeFilterAndRenderMenu() {
        // Arrange
        givenOpenScopeFilter();

        // Act
        controller.handleRightClick(PLAYER_ID, menu, SCOPE_FILTER_SLOT);

        // Assert
        verify(menu).backwardScopeFilter();
        verify(service).renderMenu(menu, PLAYER_ID);
        verifyNoInteractions(eventPublisher, trackerService);
    }

    @Test
    void openMenu_ShouldScheduleTheWholeOpeningBeforeAccessingMenus() {
        // Arrange
        PlatformTaskScheduler scheduler = mock(PlatformTaskScheduler.class);
        controller = new QuestGuiController(eventPublisher, manager, service, trackerService, scheduler);

        // Act
        controller.openMenu(PLAYER_ID);

        // Assert
        verify(scheduler).executeForPlayer(eq(PLAYER_ID), any(Runnable.class));
        verifyNoInteractions(manager, service, eventPublisher, trackerService);
    }

    @Test
    void deferredClick_ShouldIgnoreAMenuClosedBeforeExecution() {
        // Arrange
        PlatformTaskScheduler scheduler = mock(PlatformTaskScheduler.class);
        controller = new QuestGuiController(eventPublisher, manager, service, trackerService, scheduler);
        ArgumentCaptor<Runnable> callback = ArgumentCaptor.forClass(Runnable.class);

        // Act
        controller.handleLeftClick(PLAYER_ID, menu, SCOPE_FILTER_SLOT);
        verify(scheduler).executeForPlayer(eq(PLAYER_ID), callback.capture());
        callback.getValue().run();

        // Assert
        verifyNoInteractions(menu, service, eventPublisher, trackerService);
    }

    @Test
    void deferredClick_ShouldIgnoreAMenuReplacedBeforeExecution() {
        // Arrange
        PlatformTaskScheduler scheduler = mock(PlatformTaskScheduler.class);
        controller = new QuestGuiController(eventPublisher, manager, service, trackerService, scheduler);
        ArgumentCaptor<Runnable> callback = ArgumentCaptor.forClass(Runnable.class);
        QuestGuiMenu replacement = mock(QuestGuiMenu.class);
        when(manager.get(PLAYER_ID)).thenReturn(Optional.of(replacement));

        // Act
        controller.handleRightClick(PLAYER_ID, menu, SCOPE_FILTER_SLOT);
        verify(scheduler).executeForPlayer(eq(PLAYER_ID), callback.capture());
        callback.getValue().run();

        // Assert
        verifyNoInteractions(menu, replacement, service, eventPublisher, trackerService);
    }

    /** Marks the supplied slot as the scope control and exposes this menu through the manager. */
    private void givenOpenScopeFilter() {
        when(menu.isScopeFilterButton(SCOPE_FILTER_SLOT)).thenReturn(true);
        when(manager.get(PLAYER_ID)).thenReturn(Optional.of(menu));
    }
}
