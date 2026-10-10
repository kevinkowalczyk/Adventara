package de.htwsaar.stl.adventara.quest.bukkit.menu.view;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestViewAssemblerTest {

    private static final UUID PLAYER_ID = UUID.fromString("470bf704-91cd-4381-9439-24fa73510424");
    private static final String QUEST_KEY = "deliver_supplies";
    private static final String COMPLETED_QUEST_KEY = "gather_supplies";
    private static final String OBJECTIVE_KEY = "logs";
    private static final String NPC_ID = "village_guard";
    private static final String NPC_NAME = "Village Guard";
    private static final int DELIVERED_LOGS = 4;

    @Mock
    private QuestProgressService progressService;
    @Mock
    private SkillProgressionService skillService;
    @Mock
    private NpcRepository npcRepository;

    @Test
    void assemble_ShouldSharePlayerContextAndResolveDeliveryNpcAndSavedProgress() {
        Quest quest = deliveryQuest();
        NpcDefinition npc = new NpcDefinition();
        npc.setDisplayName(NPC_NAME);
        when(npcRepository.find(NPC_ID)).thenReturn(Optional.of(npc));
        when(skillService.getSkills(PLAYER_ID)).thenReturn(List.of());
        when(progressService.getQuestProgress(PLAYER_ID)).thenReturn(Map.of(
                QUEST_KEY,
                new QuestProgress(Map.of(OBJECTIVE_KEY, DELIVERED_LOGS), Map.of())
        ));

        QuestView view = new QuestViewAssembler(progressService, skillService, npcRepository)
                .assemble(
                        PLAYER_ID,
                        List.of(quest),
                        Map.of(QUEST_KEY, QuestStatus.ACTIVE,
                                COMPLETED_QUEST_KEY, QuestStatus.COMPLETED),
                        Optional.of(NPC_ID)
                ).getFirst();

        assertThat(view.status()).isEqualTo(QuestStatus.ACTIVE);
        assertThat(view.progress()).containsEntry(OBJECTIVE_KEY, DELIVERED_LOGS);
        assertThat(view.requirementContext().completedQuests()).containsExactly(COMPLETED_QUEST_KEY);
        assertThat(view.requirementContext().activatedViaNpc()).contains(NPC_ID);
        assertThat(view.npcDisplayNames()).containsEntry(NPC_ID, NPC_NAME);
        verify(progressService, times(1)).getQuestProgress(PLAYER_ID);
        verify(skillService, times(1)).getSkills(PLAYER_ID);
        verify(npcRepository, times(1)).find(NPC_ID);
    }

    @Test
    void assemble_ShouldUseLockedStatusAndNpcIdWhenPlayerAndNpcDataAreMissing() {
        Quest quest = deliveryQuest();
        when(npcRepository.find(NPC_ID)).thenReturn(Optional.empty());
        when(skillService.getSkills(PLAYER_ID)).thenReturn(List.of());
        when(progressService.getQuestProgress(PLAYER_ID)).thenReturn(Map.of());

        QuestView view = new QuestViewAssembler(progressService, skillService, npcRepository)
                .assemble(PLAYER_ID, List.of(quest), Map.of(), Optional.empty())
                .getFirst();

        assertThat(view.status()).isEqualTo(QuestStatus.LOCKED);
        assertThat(view.progress()).isEmpty();
        assertThat(view.requirementContext().activatedViaNpc()).isEmpty();
        assertThat(view.npcDisplayNames()).containsEntry(NPC_ID, NPC_ID);
    }

    @Test
    void assembleForJournal_ShouldExplainRewardClaimWithoutChangingNpcCards() {
        // Arrange
        Quest quest = deliveryQuest();
        when(npcRepository.find(NPC_ID)).thenReturn(Optional.empty());
        when(skillService.getSkills(PLAYER_ID)).thenReturn(List.of());
        when(progressService.getQuestProgress(PLAYER_ID)).thenReturn(Map.of());
        QuestViewAssembler assembler =
                new QuestViewAssembler(progressService, skillService, npcRepository);
        Map<String, QuestStatus> statuses = Map.of(QUEST_KEY, QuestStatus.READY);

        // Act
        QuestView journal = assembler.assembleForJournal(
                PLAYER_ID, List.of(quest), statuses, Optional.empty()).getFirst();
        QuestView npc = assembler.assemble(
                PLAYER_ID, List.of(quest), statuses, Optional.of(NPC_ID)).getFirst();

        // Assert
        assertThat(journal.journalActionText()).contains(
                "Left click in your Quest Journal to complete this quest and claim its rewards.");
        assertThat(npc.journalActionText()).isEmpty();
        assertThat(npc.requirementContext().activatedViaNpc()).contains(NPC_ID);
    }

    private Quest deliveryQuest() {
        Requirement requirement = new TalkToNpcRequirement(NPC_ID);

        Objective objective = new DeliveryObjective(OBJECTIVE_KEY, "Deliver items", NPC_ID, "oak_log", 1);

        Quest quest = new Quest();
        quest.setId(QUEST_KEY);
        quest.setRequirements(List.of(requirement));
        quest.setObjectives(List.of(objective));
        return quest;
    }
}
