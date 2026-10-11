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
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.quest.application.service.QuestStatusWriter;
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
    QuestStatusQuery statusQuery;

    @Mock
    QuestStatusWriter statusWriter;

    @Mock
    QuestProgressService progressService;

    @Mock
    QuestCatalogQuery questService;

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

        when(statusQuery.statusOf(player, questName)).thenReturn(Optional.of(QuestStatus.UNLOCKED));

        questLifecycleService.activateQuest(player, questName);

        verify(statusWriter).write(player, questName, QuestStatus.ACTIVE);
        verify(progressService).createProgress(player, questName);
    }

    @Test
    void activateQuest_ShouldDoNothing_WhenNotUnlocked() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusQuery.statusOf(player, questName)).thenReturn(Optional.of(QuestStatus.ACTIVE));

        questLifecycleService.activateQuest(player, questName);

        verify(statusWriter, never()).write(any(), any(), any());
        verify(progressService, never()).createProgress(any(), any());
    }

    @Test
    void readyQuest_ShouldUpdateToReady_WhenActive() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusQuery.statusOf(player, questName)).thenReturn(Optional.of(QuestStatus.ACTIVE));

        questLifecycleService.readyQuest(player, questName);

        verify(statusWriter).write(player, questName, QuestStatus.READY);
    }

    @Test
    void readyQuest_ShouldDoNothing_WhenNotActive() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusQuery.statusOf(player, questName)).thenReturn(Optional.of(QuestStatus.READY));

        questLifecycleService.readyQuest(player, questName);

        verify(statusWriter, never()).write(any(), any(), any());
    }

    @Test
    void completeQuest_ShouldUpdateToCompletedAndUnlockDependencies_WhenReady() {
        // Arrange
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(statusQuery.statusOf(player, questName)).thenReturn(Optional.of(QuestStatus.READY));
        when(campaignService.getPlayableQuestNames(player)).thenReturn(
                Set.of(questName),
                Set.of("LockedQuest1")
        );

        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of("LockedQuest1"));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        givenRequirements("LockedQuest1", List.of());
        givenQuest(questName, Availability.DEFAULT);

        // Act
        questLifecycleService.completeQuest(player, questName);

        // Assert
        verify(statusWriter).write(player, questName, QuestStatus.COMPLETED);
        verify(statusWriter).write(player, "LockedQuest1", QuestStatus.UNLOCKED);
    }

    @Test
    void completeQuest_ShouldDoNothing_WhenNotReady() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";
        when(campaignService.getPlayableQuestNames(player)).thenReturn(Set.of(questName));
        when(statusQuery.statusOf(player, questName)).thenReturn(Optional.of(QuestStatus.COMPLETED));

        questLifecycleService.completeQuest(player, questName);

        verify(statusWriter, never()).write(any(), any(), any());
        verify(statusQuery, never()).keysWithStatus(any(), any());
    }

    @Test
    void completeQuest_ShouldDoNothing_WhenQuestIsOutsidePlayableScope() {
        UUID player = UUID.randomUUID();
        String questName = "QuestFromInactiveCampaign";
        when(campaignService.getPlayableQuestNames(player)).thenReturn(Set.of());

        questLifecycleService.completeQuest(player, questName);

        verifyNoInteractions(statusQuery, statusWriter, questService, progressService, eventPublisher);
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

        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED)).thenReturn(lockedQuests);

        Set<String> completedQuests = new HashSet<>(List.of("LockedQuest1"));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED)).thenReturn(completedQuests);

        givenRequirements(lockedQuest1, List.of(requirement));
        givenRequirements(lockedQuest2, Arrays.asList(requirement, requirement2));

        // Act
        questLifecycleService.unlockQuests(player, lockedQuests);

        // Assert
        verify(statusWriter).write(player, lockedQuest1, QuestStatus.UNLOCKED);
        verify(statusWriter, never()).write(player, lockedQuest2, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldUnlockQuest_WhenSkillRequirementMetExactly() {
        // Arrange
        UUID player = UUID.randomUUID();
        String lockedQuest = "LockedQuest1";

        Requirement skillRequirement = new SkillLevelRequirement(SkillType.COMBAT, 3);

        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(lockedQuest));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        givenRequirements(lockedQuest, List.of(skillRequirement));

        Skill combatSkill = new Skill(3, 0, SkillType.COMBAT);

        when(skillProgressionService.getSkills(player))
                .thenReturn(List.of(combatSkill));

        // Act
        questLifecycleService.unlockQuests(player, Set.of(lockedQuest));

        // Assert
        verify(statusWriter).write(player, lockedQuest, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldNotUnlockQuest_WhenSkillLevelTooLow() {
        // Arrange
        UUID player = UUID.randomUUID();
        String lockedQuest = "LockedQuest1";

        Requirement skillRequirement = new SkillLevelRequirement(SkillType.COMBAT, 5);

        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(lockedQuest));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        givenRequirements(lockedQuest, List.of(skillRequirement));

        Skill combatSkill = new Skill(2, 0, SkillType.COMBAT);

        when(skillProgressionService.getSkills(player))
                .thenReturn(List.of(combatSkill));

        // Act
        questLifecycleService.unlockQuests(player, Set.of(lockedQuest));

        // Assert
        verify(statusWriter, never()).write(player, lockedQuest, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldUnlockQuest_WhenSkillLevelExceedsRequirement() {
        // Arrange
        UUID player = UUID.randomUUID();
        String lockedQuest = "LockedQuest1";

        Requirement skillRequirement = new SkillLevelRequirement(SkillType.COMBAT, 1);

        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(lockedQuest));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        givenRequirements(lockedQuest, List.of(skillRequirement));

        Skill combatSkill = new Skill(5, 0, SkillType.COMBAT);

        when(skillProgressionService.getSkills(player))
                .thenReturn(List.of(combatSkill));

        // Act
        questLifecycleService.unlockQuests(player, Set.of(lockedQuest));

        // Assert
        verify(statusWriter).write(player, lockedQuest, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldNotUnlockQuest_WhenSkillTypeDoesNotMatch() {
        // Arrange
        UUID player = UUID.randomUUID();
        String lockedQuest = "LockedQuest1";

        Requirement skillRequirement = new SkillLevelRequirement(SkillType.COMBAT, 1);

        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(lockedQuest));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        givenRequirements(lockedQuest, List.of(skillRequirement));

        Skill miningSkill = new Skill(10, 0, SkillType.MINING);

        when(skillProgressionService.getSkills(player))
                .thenReturn(List.of(miningSkill));

        // Act
        questLifecycleService.unlockQuests(player, Set.of(lockedQuest));

        // Assert
        verify(statusWriter, never()).write(player, lockedQuest, QuestStatus.UNLOCKED);
    }

    @Test
    void unlockQuests_ShouldLeaveLockedQuestUntouched_WhenOutsidePlayableScope() {
        // Arrange
        UUID player = UUID.randomUUID();
        String activeCampaignQuest = "ActiveCampaignQuest";
        String otherCampaignQuest = "OtherCampaignQuest";
        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(activeCampaignQuest, otherCampaignQuest));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        givenRequirements(activeCampaignQuest, List.of());

        // Act
        questLifecycleService.unlockQuests(player, Set.of(activeCampaignQuest));

        // Assert
        verify(statusWriter).write(player, activeCampaignQuest, QuestStatus.UNLOCKED);
        verify(statusWriter, never()).write(
                player,
                otherCampaignQuest,
                QuestStatus.UNLOCKED
        );
        verify(questService, never()).getQuest(otherCampaignQuest);
    }

    @Test
    void unlockQuests_ShouldEvaluateDuplicateCandidateOnlyOnce() {
        // Arrange
        UUID player = UUID.randomUUID();
        String questName = "CampaignQuest";
        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(questName));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        givenRequirements(questName, List.of());

        // Act
        questLifecycleService.unlockQuests(player, List.of(questName, questName));

        // Assert
        verify(statusWriter).write(player, questName, QuestStatus.UNLOCKED);
        verify(questService).getQuest(questName);

    }

    @Test
    void unlockQuests_ShouldKeepDialogueQuestLockedUntilExplicitUnlock() {
        // Arrange
        UUID player = UUID.randomUUID();
        String dialogueQuest = "DialogueQuest";
        String defaultQuest = "DefaultQuest";
        when(campaignService.getPlayableQuestNames(player))
                .thenReturn(Set.of(dialogueQuest, defaultQuest));
        when(statusQuery.keysWithStatus(player, QuestStatus.LOCKED))
                .thenReturn(Set.of(dialogueQuest, defaultQuest));
        when(statusQuery.keysWithStatus(player, QuestStatus.COMPLETED))
                .thenReturn(Set.of());
        givenRequirements(defaultQuest, List.of());
        givenQuest(dialogueQuest, Availability.DIALOGUE);

        // Act
        questLifecycleService.unlockQuests(player);

        // Assert
        verify(statusWriter).write(player, defaultQuest, QuestStatus.UNLOCKED);
        verify(statusWriter, never()).write(player, dialogueQuest, QuestStatus.UNLOCKED);
            }

    @Test
    void annotatedRegistration_ShouldDispatchUntilItsHandleIsClosed() {
        // Arrange
        EventBus eventBus = new EventBus();
        UUID player = UUID.randomUUID();
        String questKey = "event_quest";
        when(statusQuery.statusOf(player, questKey)).thenReturn(Optional.of(QuestStatus.ACTIVE));

        // Act
        eventBus.register(questLifecycleService);
        eventBus.post(new QuestReadyEvent(player, questKey));
        eventBus.unregister(questLifecycleService);
        eventBus.post(new QuestReadyEvent(player, questKey));

        // Assert
        verify(statusWriter).write(player, questKey, QuestStatus.READY);
        verify(progressService).deleteProgress(player, questKey);
    }

    @Test
    void activateQuest_ShouldPublishActivatedEvent() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = "dialogue_quest";
        when(statusQuery.statusOf(playerId, questKey)).thenReturn(Optional.of(QuestStatus.UNLOCKED));

        // Act
        questLifecycleService.activateQuest(playerId, questKey);

        // Assert
        verify(statusWriter).write(playerId, questKey, QuestStatus.ACTIVE);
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
        when(statusQuery.statusOf(playerId, questKey))
                .thenReturn(Optional.of(QuestStatus.LOCKED), Optional.of(QuestStatus.LOCKED), Optional.of(QuestStatus.UNLOCKED));

        // Act
        AcceptanceResult result = questLifecycleService.acceptQuestFromDialogue(playerId, questKey);

        // Assert
        assertThat(result).as("dialogue acceptance should succeed for a locked quest")
                .isEqualTo(AcceptanceResult.UNLOCKED);
        var order = inOrder(statusWriter);
        order.verify(statusWriter).write(playerId, questKey, QuestStatus.UNLOCKED);
        order.verify(statusWriter).write(playerId, questKey, QuestStatus.ACTIVE);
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
        when(statusQuery.statusOf(playerId, questKey)).thenReturn(Optional.of(QuestStatus.READY));
        when(statusQuery.keysWithStatus(playerId, QuestStatus.COMPLETED)).thenReturn(Set.of());
        when(statusQuery.keysWithStatus(playerId, QuestStatus.LOCKED)).thenReturn(Set.of());
        givenQuest(questKey, Availability.DEFAULT);

        // Act
        questLifecycleService.completeQuest(playerId, questKey);

        // Assert
        verify(statusWriter).write(playerId, questKey, QuestStatus.COMPLETED);
        var eventCaptor = org.mockito.ArgumentCaptor.forClass(QuestCompletedEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPlayer()).as("completion event should identify the player")
                .isEqualTo(playerId);
        assertThat(eventCaptor.getValue().getQuest()).as("completion event should contain the completed quest")
                .isSameAs(questService.getQuest(questKey).orElseThrow());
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
        when(statusQuery.statusOf(playerId, questKey)).thenReturn(Optional.of(status));

        // Act
        AcceptanceResult result = questLifecycleService.acceptQuestFromDialogue(playerId, questKey);

        // Assert
        assertThat(result).as("existing quest status should produce the corresponding acceptance result")
                .isEqualTo(expected);
        verify(statusWriter, never()).write(any(), any(), any());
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
        when(statusQuery.keysWithStatus(playerId, QuestStatus.COMPLETED)).thenReturn(Set.of());
        when(statusQuery.keysWithStatus(playerId, QuestStatus.LOCKED)).thenReturn(Set.of(questKey));
        givenRequirements(questKey, List.of());

        // Act
        questLifecycleService.unlockQuests(playerId, List.of(questKey));

        // Assert
        verify(statusWriter).write(playerId, questKey, QuestStatus.UNLOCKED);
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
        verify(statusWriter, never()).write(any(), any(), any());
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
        verify(statusWriter).write(playerId, questKey, QuestStatus.UNLOCKED);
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
        when(statusQuery.statusOf(playerId, questKey)).thenReturn(Optional.of(QuestStatus.READY));
        when(campaignService.getPlayableQuestNames(playerId))
                .thenReturn(Set.of(questKey), Set.of());
        givenQuest(questKey, Availability.DEFAULT);

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        verify(statusWriter).write(playerId, questKey, QuestStatus.COMPLETED);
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
        when(statusQuery.statusOf(playerId, questKey)).thenReturn(Optional.of(QuestStatus.UNLOCKED));

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        verify(statusWriter).write(playerId, questKey, QuestStatus.ACTIVE);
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
        when(questService.getQuest(questKey)).thenReturn(Optional.of(quest));
        when(statusQuery.statusOf(playerId, questKey)).thenReturn(
                Optional.of(QuestStatus.LOCKED), Optional.of(QuestStatus.UNLOCKED), Optional.of(QuestStatus.UNLOCKED));
        when(statusQuery.keysWithStatus(playerId, QuestStatus.COMPLETED))
                .thenReturn(Set.of("prerequisite_quest"));
        when(skillProgressionService.getSkills(playerId)).thenReturn(List.of());

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        verify(statusWriter).write(playerId, questKey, QuestStatus.UNLOCKED);
        verify(progressService, never()).createProgress(any(), any());
        verify(eventPublisher).publish(isA(QuestUnlockedEvent.class));

        // Act
        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        // Assert
        var statusOrder = inOrder(statusWriter);
        statusOrder.verify(statusWriter).write(playerId, questKey, QuestStatus.UNLOCKED);
        statusOrder.verify(statusWriter).write(playerId, questKey, QuestStatus.ACTIVE);
        verify(progressService).createProgress(playerId, questKey);
        var eventOrder = inOrder(eventPublisher);
        eventOrder.verify(eventPublisher).publish(isA(QuestUnlockedEvent.class));
        eventOrder.verify(eventPublisher).publish(isA(QuestActivatedEvent.class));
    }

    /** Provides a default quest whose requirements decide automatic unlocking. */
    private void givenRequirements(String questKey, List<? extends Requirement> requirements) {
        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setMethod(Availability.DEFAULT);
        quest.setRequirements(List.copyOf(requirements));
        lenient().doReturn(Optional.of(quest)).when(questService).getQuest(questKey);
    }

    private void givenQuest(String questKey, Availability availability) {
        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setMethod(availability);
        doReturn(Optional.of(quest)).when(questService).getQuest(questKey);
    }

    /** Provides a locked quest whose NPC requirement controls the unlock decision. */
    private void givenLockedNpcQuest(UUID playerId, String questKey, Set<String> completedQuests) {
        Quest quest = new Quest();
        quest.setRequirements(List.of(new CompletedQuestRequirement("prerequisite_quest")));
        when(questService.getQuest(questKey)).thenReturn(Optional.of(quest));
        when(statusQuery.statusOf(playerId, questKey)).thenReturn(Optional.of(QuestStatus.LOCKED));
        when(statusQuery.keysWithStatus(playerId, QuestStatus.COMPLETED)).thenReturn(completedQuests);
    }

    @Test
    void onQuestInteraction_ShouldIgnoreUnknownQuest() {
        UUID playerId = UUID.randomUUID();
        String questKey = "missing_quest";

        questLifecycleService.onQuestInteraction(
                new de.htwsaar.stl.adventara.quest.domain.events.status.QuestInteractionEvent(
                        playerId, questKey));

        verify(statusWriter, never()).write(any(), any(), any());
        verifyNoInteractions(progressService, eventPublisher);
    }

    @Test
    void unlockQuestFromNpc_ShouldIgnoreLockedQuestWithoutDefinition() {
        UUID playerId = UUID.randomUUID();
        String questKey = "removed_quest";
        when(statusQuery.statusOf(playerId, questKey)).thenReturn(Optional.of(QuestStatus.LOCKED));

        questLifecycleService.unlockQuestFromNpc(playerId, questKey, "miner");

        verify(statusWriter, never()).write(any(), any(), any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void acceptQuestFromDialogue_ShouldActivateAlreadyUnlockedQuest() {
        UUID playerId = UUID.randomUUID();
        String questKey = "dialogue_quest";
        when(statusQuery.statusOf(playerId, questKey))
                .thenReturn(Optional.of(QuestStatus.UNLOCKED), Optional.of(QuestStatus.UNLOCKED));

        AcceptanceResult result = questLifecycleService.acceptQuestFromDialogue(playerId, questKey);

        assertThat(result).as("accepting an unlocked quest through dialogue should start it")
                .isEqualTo(AcceptanceResult.UNLOCKED);
        verify(statusWriter).write(playerId, questKey, QuestStatus.ACTIVE);
        verify(progressService).createProgress(playerId, questKey);
        verify(eventPublisher).publish(isA(QuestActivatedEvent.class));
    }
}
