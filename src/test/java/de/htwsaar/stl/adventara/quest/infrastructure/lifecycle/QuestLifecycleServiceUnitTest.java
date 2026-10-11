package de.htwsaar.stl.adventara.quest.infrastructure.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestActivatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestUnlockedEvent;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.AcceptanceResult;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import java.util.*;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestLifecycleServiceUnitTest {

    @InjectMocks
    QuestLifecycleServiceImpl questLifecycleService;

    @Mock
    QuestStatusService statusService;

    @Mock
    QuestProgressService progressService;

    @Mock
    QuestService questService;

    @Mock
    SkillProgressionService skillProgressionService;

    @Mock
    DomainEventPublisher eventPublisher;

    @Mock
    CampaignService campaignService;

    @Test
    void activateQuest_ShouldUpdateStatusToActiveAndCreateProgress_WhenUnlocked() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";

        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.UNLOCKED);

        questLifecycleService.activateQuest(player, questName);

        verify(statusService).updateStatus(player, questName, QuestStatus.ACTIVE);
        verify(progressService).createProgress(player, questName);
    }

    @Test
    void activateQuest_ShouldDoNothing_WhenNotUnlocked() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.ACTIVE);

        questLifecycleService.activateQuest(player, questName);

        verify(statusService, never()).updateStatus(any(), any(), any());
        verify(progressService, never()).createProgress(any(), any());
    }

    @Test
    void readyQuest_ShouldUpdateToReady_WhenActive() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.ACTIVE);

        questLifecycleService.readyQuest(player, questName);

        verify(statusService).updateStatus(player, questName, QuestStatus.READY);
    }

    @Test
    void readyQuest_ShouldDoNothing_WhenNotActive() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.READY);

        questLifecycleService.readyQuest(player, questName);

        verify(statusService, never()).updateStatus(any(), any(), any());
    }

    @Test
    void completeQuest_ShouldUpdateToCompletedAndUnlockDependencies_WhenReady() {
        // Arrange
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.READY);
        when(campaignService.getPlayableQuestNames(player)).thenReturn(
                Set.of(questName),
                Set.of("LockedQuest1")
        );

        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of("LockedQuest1"));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements("LockedQuest1"))
                .thenReturn(List.of());
        givenQuest(questName, Availability.DEFAULT);
        givenQuest("LockedQuest1", Availability.DEFAULT);

        // Act
        questLifecycleService.completeQuest(player, questName);

        // Assert
        verify(statusService).updateStatus(player, questName, QuestStatus.COMPLETED);
        verify(statusService).updateStatus(player, "LockedQuest1", QuestStatus.UNLOCKED);
    }

    @Test
    void completeQuest_ShouldDoNothing_WhenNotReady() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(campaignService.getPlayableQuestNames(player)).thenReturn(Set.of(questName));
        when(statusService.getQuestStatus(player, questName)).thenReturn(QuestStatus.COMPLETED);

        questLifecycleService.completeQuest(player, questName);

        verify(statusService, never()).updateStatus(any(), any(), any());
        verify(statusService, never()).getQuestsWithStatus(any(), any());
    }

    @Test
    void completeQuest_ShouldDoNothing_WhenQuestIsOutsidePlayableScope() {
        UUID player = UUID.randomUUID();
        String questName = "QuestFromInactiveCampaign";
        when(campaignService.getPlayableQuestNames(player)).thenReturn(Set.of());

        questLifecycleService.completeQuest(player, questName);

        verifyNoInteractions(statusService, questService, progressService, eventPublisher);
    }

    @Test
    void unlockQuests_ShouldUnlockEligibleLockedQuests() {
        // Arrange
        UUID player = UUID.randomUUID();

        Requirement requirement = new CompletedQuestRequirement("LockedQuest1");

        Requirement requirement2 = new CompletedQuestRequirement("missing_quest");

        String lockedQuest1 = "LockedQuest1";
        String lockedQuest2 = "LockedQuest2";

        Set<String> lockedQuests = new HashSet<>(Arrays.asList(lockedQuest1, lockedQuest2));

        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED)).thenReturn(lockedQuests);

        Set<String> completedQuests = new HashSet<>(List.of("LockedQuest1"));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED)).thenReturn(completedQuests);

        when(questService.getRequirements(lockedQuest1)).thenReturn(List.of(requirement));
        when(questService.getRequirements(lockedQuest2)).thenReturn(Arrays.asList(requirement, requirement2));
        givenQuest(lockedQuest1, Availability.DEFAULT);
        givenQuest(lockedQuest2, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(player, lockedQuests);

        // Assert
        verify(statusService).updateStatus(player, lockedQuest1, QuestStatus.UNLOCKED);
        verify(statusService, never()).updateStatus(player, lockedQuest2, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldUnlockQuest_WhenSkillRequirementMetExactly() {
        // Arrange
        UUID player = UUID.randomUUID();
        String lockedQuest = "LockedQuest1";

        Requirement skillRequirement = new SkillLevelRequirement(SkillType.COMBAT, 3);

        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(lockedQuest));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements(lockedQuest))
                .thenReturn(List.of(skillRequirement));

        Skill combatSkill = new Skill(3, 0, SkillType.COMBAT);

        when(skillProgressionService.getSkills(player))
                .thenReturn(List.of(combatSkill));
        givenQuest(lockedQuest, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(player, Set.of(lockedQuest));

        // Assert
        verify(statusService).updateStatus(player, lockedQuest, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldNotUnlockQuest_WhenSkillLevelTooLow() {
        // Arrange
        UUID player = UUID.randomUUID();
        String lockedQuest = "LockedQuest1";

        Requirement skillRequirement = new SkillLevelRequirement(SkillType.COMBAT, 5);

        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(lockedQuest));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements(lockedQuest))
                .thenReturn(List.of(skillRequirement));

        Skill combatSkill = new Skill(2, 0, SkillType.COMBAT);

        when(skillProgressionService.getSkills(player))
                .thenReturn(List.of(combatSkill));
        givenQuest(lockedQuest, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(player, Set.of(lockedQuest));

        // Assert
        verify(statusService, never()).updateStatus(player, lockedQuest, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldUnlockQuest_WhenSkillLevelExceedsRequirement() {
        // Arrange
        UUID player = UUID.randomUUID();
        String lockedQuest = "LockedQuest1";

        Requirement skillRequirement = new SkillLevelRequirement(SkillType.COMBAT, 1);

        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(lockedQuest));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements(lockedQuest))
                .thenReturn(List.of(skillRequirement));

        Skill combatSkill = new Skill(5, 0, SkillType.COMBAT);

        when(skillProgressionService.getSkills(player))
                .thenReturn(List.of(combatSkill));
        givenQuest(lockedQuest, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(player, Set.of(lockedQuest));

        // Assert
        verify(statusService).updateStatus(player, lockedQuest, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldNotUnlockQuest_WhenSkillTypeDoesNotMatch() {
        // Arrange
        UUID player = UUID.randomUUID();
        String lockedQuest = "LockedQuest1";

        Requirement skillRequirement = new SkillLevelRequirement(SkillType.COMBAT, 1);

        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(lockedQuest));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements(lockedQuest))
                .thenReturn(List.of(skillRequirement));

        Skill miningSkill = new Skill(10, 0, SkillType.MINING);

        when(skillProgressionService.getSkills(player))
                .thenReturn(List.of(miningSkill));
        givenQuest(lockedQuest, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(player, Set.of(lockedQuest));

        // Assert
        verify(statusService, never()).updateStatus(player, lockedQuest, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldLeaveLockedQuestUntouched_WhenOutsidePlayableScope() {
        // Arrange
        UUID player = UUID.randomUUID();
        String activeCampaignQuest = "ActiveCampaignQuest";
        String otherCampaignQuest = "OtherCampaignQuest";
        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(activeCampaignQuest, otherCampaignQuest));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements(activeCampaignQuest)).thenReturn(List.of());
        givenQuest(activeCampaignQuest, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(player, Set.of(activeCampaignQuest));

        // Assert
        verify(statusService).updateStatus(player, activeCampaignQuest, QuestStatus.UNLOCKED);
        verify(statusService, never()).updateStatus(
                player,
                otherCampaignQuest,
                QuestStatus.UNLOCKED
        );
        verify(questService, never()).getRequirements(otherCampaignQuest);
    }

    @Test
    void unlockQuests_ShouldEvaluateDuplicateCandidateOnlyOnce() {
        // Arrange
        UUID player = UUID.randomUUID();
        String questName = "CampaignQuest";
        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(questName));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements(questName)).thenReturn(List.of());
        givenQuest(questName, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(player, List.of(questName, questName));

        // Assert
        verify(statusService).updateStatus(player, questName, QuestStatus.UNLOCKED);
        verify(questService).getRequirements(questName);

    }

    @Test
    void unlockQuests_ShouldKeepDialogueQuestLockedUntilExplicitUnlock() {
        // Arrange
        UUID player = UUID.randomUUID();
        String dialogueQuest = "DialogueQuest";
        String defaultQuest = "DefaultQuest";
        when(campaignService.getPlayableQuestNames(player))
                .thenReturn(Set.of(dialogueQuest, defaultQuest));
        when(statusService.getQuestsWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(dialogueQuest, defaultQuest));
        when(statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        when(questService.getRequirements(defaultQuest)).thenReturn(List.of());
        givenQuest(dialogueQuest, Availability.DIALOGUE);
        givenQuest(defaultQuest, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(player);

        // Assert
        verify(statusService).updateStatus(player, defaultQuest, QuestStatus.UNLOCKED);
        verify(statusService, never()).updateStatus(player, dialogueQuest, QuestStatus.UNLOCKED);
        verify(questService, never()).getRequirements(dialogueQuest);
    }

    @Test
    void annotatedRegistration_ShouldDispatchUntilItsHandleIsClosed() {
        // Arrange
        EventBus eventBus = new EventBus();
        UUID player = UUID.randomUUID();
        String questKey = "event_quest";
        when(statusService.getQuestStatus(player, questKey)).thenReturn(QuestStatus.ACTIVE);

        // Act
        eventBus.register(questLifecycleService);
        eventBus.post(new QuestReadyEvent(player, questKey));
        eventBus.unregister(questLifecycleService);
        eventBus.post(new QuestReadyEvent(player, questKey));

        // Assert
        verify(statusService).updateStatus(player, questKey, QuestStatus.READY);
        verify(progressService).deleteProgress(player, questKey);
    }

    @Test
    void activateQuest_ShouldPublishActivatedEvent() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "dialogue_quest";
        when(statusService.getQuestStatus(playerId, questKey)).thenReturn(QuestStatus.UNLOCKED);

        // Act
        questLifecycleService.activateQuest(playerId, questKey);

        // Assert
        verify(statusService).updateStatus(playerId, questKey, QuestStatus.ACTIVE);
        verify(progressService).createProgress(playerId, questKey);
        var eventCaptor = org.mockito.ArgumentCaptor.forClass(QuestActivatedEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPlayer()).as("activation event should identify the player")
                .isEqualTo(playerId);
        assertThat(eventCaptor.getValue().getQuestKey()).as("activation event should identify the quest")
                .isEqualTo(questKey);
    }

    @Test
    void acceptQuestFromDialogue_ShouldUnlockAndActivateLockedQuest() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "dialogue_quest";
        when(statusService.getQuestStatus(playerId, questKey))
                .thenReturn(QuestStatus.LOCKED, QuestStatus.LOCKED, QuestStatus.UNLOCKED);

        // Act
        AcceptanceResult result = questLifecycleService.acceptQuestFromDialogue(playerId, questKey);

        // Assert
        assertThat(result).as("dialogue acceptance should succeed for a locked quest")
                .isEqualTo(AcceptanceResult.UNLOCKED);
        var order = inOrder(statusService);
        order.verify(statusService).updateStatus(playerId, questKey, QuestStatus.UNLOCKED);
        order.verify(statusService).updateStatus(playerId, questKey, QuestStatus.ACTIVE);
        verify(progressService).createProgress(playerId, questKey);
        verify(eventPublisher).publish(isA(QuestUnlockedEvent.class));
        verify(eventPublisher).publish(isA(QuestActivatedEvent.class));
    }

    @Test
    void completeQuest_ShouldPublishCompletedEventForReadyQuest() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "ready_quest";
        when(campaignService.getPlayableQuestNames(playerId)).thenReturn(Set.of(questKey));
        when(statusService.getQuestStatus(playerId, questKey)).thenReturn(QuestStatus.READY);
        when(statusService.getQuestsWithStatus(playerId, QuestStatus.COMPLETED)).thenReturn(Set.of());
        when(statusService.getQuestsWithStatus(playerId, QuestStatus.LOCKED)).thenReturn(Set.of());
        givenQuest(questKey, Availability.DEFAULT);

        // Act
        questLifecycleService.completeQuest(playerId, questKey);

        // Assert
        verify(statusService).updateStatus(playerId, questKey, QuestStatus.COMPLETED);
        var eventCaptor = org.mockito.ArgumentCaptor.forClass(QuestCompletedEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPlayer()).as("completion event should identify the player")
                .isEqualTo(playerId);
        assertThat(eventCaptor.getValue().getQuest()).as("completion event should contain the completed quest")
                .isSameAs(questService.getQuest(questKey));
    }

    @ParameterizedTest
    @CsvSource({
            "ACTIVE, ALREADY_ACTIVE",
            "READY, ALREADY_READY",
            "COMPLETED, ALREADY_COMPLETED"
    })
    void acceptQuestFromDialogue_ShouldReportExistingStatusWithoutChangingIt(
            QuestStatus status, AcceptanceResult expected) {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "dialogue_quest";
        when(statusService.getQuestStatus(playerId, questKey)).thenReturn(status);

        // Act
        AcceptanceResult result = questLifecycleService.acceptQuestFromDialogue(playerId, questKey);

        // Assert
        assertThat(result).as("existing quest status should produce the corresponding acceptance result")
                .isEqualTo(expected);
        verify(statusService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(progressService, eventPublisher);
    }

    @Test
    void acceptQuestFromDialogue_ShouldReportUnknownQuest() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "missing_quest";

        // Act
        AcceptanceResult result = questLifecycleService.acceptQuestFromDialogue(playerId, questKey);

        // Assert
        assertThat(result).as("an unknown quest should not be accepted")
                .isEqualTo(AcceptanceResult.QUEST_NOT_FOUND);
        verifyNoInteractions(progressService, eventPublisher);
    }

    @Test
    void unlockQuests_ShouldPublishUnlockedEventForEligibleQuest() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "eligible_quest";
        when(statusService.getQuestsWithStatus(playerId, QuestStatus.COMPLETED)).thenReturn(Set.of());
        when(statusService.getQuestsWithStatus(playerId, QuestStatus.LOCKED)).thenReturn(Set.of(questKey));
        when(questService.getRequirements(questKey)).thenReturn(List.of());
        givenQuest(questKey, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuests(playerId, List.of(questKey));

        // Assert
        verify(statusService).updateStatus(playerId, questKey, QuestStatus.UNLOCKED);
        var captor = org.mockito.ArgumentCaptor.forClass(QuestUnlockedEvent.class);
        verify(eventPublisher).publish(captor.capture());
        assertThat(captor.getValue().getQuestKey())
                .as("unlock event should identify the eligible quest")
                .isEqualTo(questKey);
    }

    @Test
    void unlockQuestFromNpc_ShouldKeepLockedQuestWhenRequirementFails() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "npc_quest";
        givenLockedNpcQuest(playerId, questKey, Set.of());

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        verify(statusService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void unlockQuestFromNpc_ShouldPublishEventWhenRequirementPasses() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "npc_quest";
        givenLockedNpcQuest(playerId, questKey, Set.of("prerequisite_quest"));

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        verify(statusService).updateStatus(playerId, questKey, QuestStatus.UNLOCKED);
        var captor = org.mockito.ArgumentCaptor.forClass(QuestUnlockedEvent.class);
        verify(eventPublisher).publish(captor.capture());
        assertThat(captor.getValue().getQuestKey())
                .as("NPC unlock event should identify the matching quest")
                .isEqualTo(questKey);
    }

    @Test
    void unlockQuestFromNpc_ShouldCompleteReadyQuest() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "ready_npc_quest";
        when(statusService.getQuestStatus(playerId, questKey)).thenReturn(QuestStatus.READY);
        when(campaignService.getPlayableQuestNames(playerId))
                .thenReturn(Set.of(questKey), Set.of());
        givenQuest(questKey, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        verify(statusService).updateStatus(playerId, questKey, QuestStatus.COMPLETED);
        var eventCaptor = org.mockito.ArgumentCaptor.forClass(QuestCompletedEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getQuest().getId())
                .as("a ready NPC quest should publish its completion")
                .isEqualTo(questKey);
    }

    @Test
    void unlockQuestFromNpc_ShouldActivateAlreadyUnlockedQuest() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "unlocked_npc_quest";
        when(statusService.getQuestStatus(playerId, questKey)).thenReturn(QuestStatus.UNLOCKED);

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        verify(statusService).updateStatus(playerId, questKey, QuestStatus.ACTIVE);
        verify(progressService).createProgress(playerId, questKey);
        var eventCaptor = org.mockito.ArgumentCaptor.forClass(QuestActivatedEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getQuestKey())
                .as("an unlocked NPC quest should publish its activation")
                .isEqualTo(questKey);
    }

    @Test
    void npcQuestOffer_ShouldRequireSeparateUnlockAndAcceptanceInteractions() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "npc_quest";
        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setRequirements(List.of(
                new CompletedQuestRequirement("prerequisite_quest"),
                new TalkToNpcRequirement("miner")));
        when(questService.getQuest(questKey)).thenReturn(quest);
        when(statusService.getQuestStatus(playerId, questKey)).thenReturn(
                QuestStatus.LOCKED, QuestStatus.UNLOCKED, QuestStatus.UNLOCKED);
        when(statusService.getQuestsWithStatus(playerId, QuestStatus.COMPLETED))
                .thenReturn(Set.of("prerequisite_quest"));
        when(skillProgressionService.getSkills(playerId)).thenReturn(List.of());

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        verify(statusService).updateStatus(playerId, questKey, QuestStatus.UNLOCKED);
        verify(progressService, never()).createProgress(any(), any());
        verify(eventPublisher).publish(isA(QuestUnlockedEvent.class));

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        var statusOrder = inOrder(statusService);
        statusOrder.verify(statusService).updateStatus(playerId, questKey, QuestStatus.UNLOCKED);
        statusOrder.verify(statusService).updateStatus(playerId, questKey, QuestStatus.ACTIVE);
        verify(progressService).createProgress(playerId, questKey);
        var eventOrder = inOrder(eventPublisher);
        eventOrder.verify(eventPublisher).publish(isA(QuestUnlockedEvent.class));
        eventOrder.verify(eventPublisher).publish(isA(QuestActivatedEvent.class));
    }

    private void givenQuest(String questKey, Availability availability) {
        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setMethod(availability);
        doReturn(quest).when(questService).getQuest(questKey);
    }

    /** Provides a locked quest whose NPC requirement controls the unlock decision. */
    private void givenLockedNpcQuest(UUID playerId, String questKey, Set<String> completedQuests) {
        Quest quest = new Quest();
        quest.setRequirements(List.of(new CompletedQuestRequirement("prerequisite_quest")));
        when(questService.getQuest(questKey)).thenReturn(quest);
        when(statusService.getQuestStatus(playerId, questKey)).thenReturn(QuestStatus.LOCKED);
        when(statusService.getQuestsWithStatus(playerId, QuestStatus.COMPLETED)).thenReturn(completedQuests);
    }

    @Test
    void onQuestInteraction_ShouldIgnoreUnknownQuest() {
        UUID playerId = UUID.randomUUID();
        String questKey = "missing_quest";

        questLifecycleService.onQuestInteraction(
                new de.htwsaar.stl.adventara.quest.domain.events.status.QuestInteractionEvent(
                        playerId, questKey));

        verify(statusService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(progressService, eventPublisher);
    }

    @Test
    void unlockQuestFromNpc_ShouldIgnoreLockedQuestWithoutDefinition() {
        UUID playerId = UUID.randomUUID();
        String questKey = "removed_quest";
        when(statusService.getQuestStatus(playerId, questKey)).thenReturn(QuestStatus.LOCKED);

        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        verify(statusService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void acceptQuestFromDialogue_ShouldActivateAlreadyUnlockedQuest() {
        UUID playerId = UUID.randomUUID();
        String questKey = "dialogue_quest";
        when(statusService.getQuestStatus(playerId, questKey))
                .thenReturn(QuestStatus.UNLOCKED, QuestStatus.UNLOCKED);

        AcceptanceResult result = questLifecycleService.acceptQuestFromDialogue(playerId, questKey);

        assertThat(result).as("accepting an unlocked quest through dialogue should start it")
                .isEqualTo(AcceptanceResult.UNLOCKED);
        verify(statusService).updateStatus(playerId, questKey, QuestStatus.ACTIVE);
        verify(progressService).createProgress(playerId, questKey);
        verify(eventPublisher).publish(isA(QuestActivatedEvent.class));
    }
}
