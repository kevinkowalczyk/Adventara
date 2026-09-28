package de.htwsaar.stl.adventara.quest.domain.lifecycle.unit;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.quest.infrastructure.lifecycle.QuestLifecycleServiceImpl;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.mockito.Mockito.*;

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
    EventBus eventBus;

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

        verifyNoInteractions(statusService, questService, progressService, eventBus);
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

    private void givenQuest(String questKey, Availability availability) {
        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setMethod(availability);
        doReturn(quest).when(questService).getQuest(questKey);
    }
}
