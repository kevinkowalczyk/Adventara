package de.htwsaar.stl.questplugin.lifecycle.Unit;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.*;

import static org.mockito.Mockito.*;

class QuestLifecycleServiceTest {

    @InjectMocks
    private QuestLifecycleService service;

    @Mock
    private QuestStatusService statusService;

    @Mock
    private QuestProgressService progressService;

    @Mock
    private QuestService questService;

    @Mock
    private EventBus eventBus;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void activateQuest_ShouldUpdateStatusToActiveAndCreateProgress_WhenUnlocked() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.UNLOCKED);

        service.activateQuest(player, questName);

        verify(statusService).updateStatus(player, questName, QuestStatus.ACTIVE);
        verify(progressService).createProgress(player, questName);
    }

    @Test
    void activateQuest_ShouldDoNothing_WhenNotUnlocked() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.ACTIVE);

        service.activateQuest(player, questName);

        verify(statusService, never()).updateStatus(any(), any(), any());
        verify(progressService, never()).createProgress(any(), any());
    }

    @Test
    void readyQuest_ShouldUpdateToReady_WhenActive() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.ACTIVE);

        service.readyQuest(player, questName);

        verify(statusService).updateStatus(player, questName, QuestStatus.READY);
    }

    @Test
    void readyQuest_ShouldDoNothing_WhenNotActive() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.READY);

        service.readyQuest(player, questName);

        verify(statusService, never()).updateStatus(any(), any(), any());
    }

    @Test
    void completeQuest_ShouldUpdateToCompletedAndUnlockDependencies_WhenReady() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.READY);

        // Stubs für den intern aufgerufenen unlockQuests(...)-Ablauf
        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of("LockedQuest1"));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements("LockedQuest1"))
                .thenReturn(List.of()); // keine Requirements -> sofort unlockbar

        service.completeQuest(player, questName);

        verify(statusService).updateStatus(player, questName, QuestStatus.COMPLETED);
        verify(statusService).updateStatus(player, "LockedQuest1", QuestStatus.UNLOCKED);
    }

    @Test
    void completeQuest_ShouldDoNothing_WhenNotReady() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.COMPLETED);

        service.completeQuest(player, questName);

        verify(statusService, never()).updateStatus(any(), any(), any());
        verify(statusService, never()).getQuestsWithStatus(any(), any());
    }

    @Test
    void unlockQuests_ShouldUnlockEligibleLockedQuests() {
        UUID player = UUID.randomUUID();
        String lockedQuest1 = "LockedQuest1";
        String lockedQuest2 = "LockedQuest2";
        Set<String> lockedQuests = new HashSet<>(Arrays.asList(lockedQuest1, lockedQuest2));
        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED)).thenReturn(lockedQuests);

        Set<String> completedQuests = new HashSet<>(Arrays.asList("Requirement1", "CompletedQuest2"));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED)).thenReturn(completedQuests);

        String questRequirements1 = "Requirement1";
        when(questService.getRequirements(lockedQuest1)).thenReturn(Collections.singletonList(questRequirements1));

        when(questService.getRequirements(lockedQuest2)).thenReturn(Arrays.asList("Requirement1", "Requirement2"));

        service.unlockQuests(player);

        verify(statusService).updateStatus(player, lockedQuest1, QuestStatus.UNLOCKED);
        verify(statusService, never()).updateStatus(player, lockedQuest2, QuestStatus.UNLOCKED);
    }
}