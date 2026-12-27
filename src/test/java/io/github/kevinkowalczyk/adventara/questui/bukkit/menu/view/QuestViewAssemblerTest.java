package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestViewAssemblerTest {

    private static final UUID PLAYER_ID = UUID.fromString("470bf704-91cd-4381-9439-24fa73510424");
    private static final QuestId QUEST_KEY = QuestId.of("deliver_supplies");
    private static final QuestId COMPLETED_QUEST_KEY = QuestId.of("gather_supplies");
    private static final ObjectiveKey OBJECTIVE_KEY = ObjectiveKey.of("logs");
    private static final NpcId NPC_ID = NpcId.of("village_guard");
    private static final String NPC_NAME = "Village Guard";
    private static final int DELIVERED_LOGS = 4;

    @Mock
    private QuestProgressQuery progressQuery;
    @Mock
    private SkillSnapshotQuery skillService;
    @Mock
    private NpcCatalogQuery npcRepository;

    @Nested
    class Assemble {

        @Test
        void sharesPlayerContextAndResolvesDeliveryNpcAndSavedProgress() {
            // Arrange
            Quest quest = deliveryQuest();
            when(npcRepository.displayNameOf(NPC_ID)).thenReturn(NPC_NAME);
            when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.of());
            when(progressQuery.allProgressOf(PLAYER_ID)).thenReturn(new PlayerQuestProgress(PLAYER_ID, Map.of(
                    QUEST_KEY,
                    new QuestProgress(Map.of(OBJECTIVE_KEY, DELIVERED_LOGS), Map.of())
            )));

            // Act
            QuestView view = new QuestViewAssembler(progressQuery, skillService, npcRepository)
                    .assemble(
                            PLAYER_ID,
                            List.of(quest),
                            Map.of(QUEST_KEY, QuestStatus.ACTIVE,
                                    COMPLETED_QUEST_KEY, QuestStatus.COMPLETED),
                            Optional.of(NPC_ID)
                    ).getFirst();

            // Assert
            assertThat(view.status()).isEqualTo(QuestStatus.ACTIVE);
            assertThat(view.progress()).containsEntry(OBJECTIVE_KEY, DELIVERED_LOGS);
            assertThat(view.requirementContext().completedQuests()).containsExactly(COMPLETED_QUEST_KEY);
            assertThat(view.requirementContext().activatedViaNpc()).contains(NPC_ID);
            assertThat(view.npcDisplayNames()).containsEntry(NPC_ID, NPC_NAME);
            verify(progressQuery, times(1)).allProgressOf(PLAYER_ID);
            verify(skillService, times(1)).snapshotsOf(PLAYER_ID);
            verify(npcRepository, times(1)).displayNameOf(NPC_ID);
        }

        @Test
        void usesLockedStatusAndNpcIdWhenPlayerAndNpcDataAreMissing() {
            // Arrange
            Quest quest = deliveryQuest();
            when(npcRepository.displayNameOf(NPC_ID)).thenReturn(NPC_ID.value());
            when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.of());
            when(progressQuery.allProgressOf(PLAYER_ID)).thenReturn(PlayerQuestProgress.empty(PLAYER_ID));

            // Act
            QuestView view = new QuestViewAssembler(progressQuery, skillService, npcRepository)
                    .assemble(PLAYER_ID, List.of(quest), Map.of(), Optional.empty())
                    .getFirst();

            // Assert
            assertThat(view.status()).isEqualTo(QuestStatus.LOCKED);
            assertThat(view.progress()).isEmpty();
            assertThat(view.requirementContext().activatedViaNpc()).isEmpty();
            assertThat(view.npcDisplayNames()).containsEntry(NPC_ID, NPC_ID.value());
        }

        @Test
        void onlyCountsTheNpcRequirementForTheNpcMenu() {
            // Arrange
            Quest quest = deliveryQuest();
            when(npcRepository.displayNameOf(NPC_ID)).thenReturn(NPC_ID.value());
            when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.of());
            when(progressQuery.allProgressOf(PLAYER_ID)).thenReturn(PlayerQuestProgress.empty(PLAYER_ID));
            QuestViewAssembler assembler =
                    new QuestViewAssembler(progressQuery, skillService, npcRepository);
            Map<QuestId, QuestStatus> statuses = Map.of(QUEST_KEY, QuestStatus.READY);

            // Act
            QuestView journal = assembler.assemble(
                    PLAYER_ID, List.of(quest), statuses, Optional.empty()).getFirst();
            QuestView npc = assembler.assemble(
                    PLAYER_ID, List.of(quest), statuses, Optional.of(NPC_ID)).getFirst();

            // Assert
            assertThat(journal.requirementContext().activatedViaNpc()).isEmpty();
            assertThat(npc.requirementContext().activatedViaNpc()).contains(NPC_ID);
        }

        @Test
        void resolvesNpcDisplayNamesForTalkToNpcObjectives() {
            // Arrange
            NpcId secondNpc = NpcId.of("miner");
            when(npcRepository.displayNameOf(secondNpc)).thenReturn("Bram");
            when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.of());
            when(progressQuery.allProgressOf(PLAYER_ID)).thenReturn(PlayerQuestProgress.empty(PLAYER_ID));
            Quest quest = Quest.builder()
                    .id(QUEST_KEY)
                    .objectives(List.of(new TalkToNpcObjective(ObjectiveKey.of("warn_bram"), "Warn Bram", secondNpc)))
                    .build();
            QuestViewAssembler assembler = new QuestViewAssembler(progressQuery, skillService, npcRepository);

            // Act
            QuestView view = assembler.assemble(
                    PLAYER_ID, List.of(quest), Map.of(QUEST_KEY, QuestStatus.ACTIVE), Optional.empty()).getFirst();

            // Assert
            assertThat(view.npcDisplayNames()).containsEntry(secondNpc, "Bram");
        }
    }

    private Quest deliveryQuest() {
        Requirement requirement = new TalkToNpcRequirement(NPC_ID);

        Objective objective = new DeliveryObjective(OBJECTIVE_KEY, "Deliver items", NPC_ID, "oak_log", 1);

        return Quest.builder()
                .id(QUEST_KEY)
                .requirements(List.of(requirement))
                .objectives(List.of(objective))
                .build();
    }
}
