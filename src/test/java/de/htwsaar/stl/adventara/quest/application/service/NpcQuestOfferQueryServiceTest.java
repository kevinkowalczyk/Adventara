package de.htwsaar.stl.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueDefinitionSource;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.QuestCondition;
import de.htwsaar.stl.adventara.dialogue.application.service.DialogueSelectionQueryService;
import de.htwsaar.stl.adventara.dialogue.application.service.DialogueQuestMenuQueryService;
import de.htwsaar.stl.adventara.dialogue.infrastructure.adapter.PlayerProgressConditionSource;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import de.htwsaar.stl.adventara.quest.application.model.NpcQuestOffer;
import de.htwsaar.stl.adventara.quest.application.model.NpcQuestOfferAction;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestDirectory;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import java.util.Optional;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NpcQuestOfferQueryServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("73e30a56-aada-4924-8ac3-8935963f75ab");
    private static final String NPC_ID = "watch_captain";
    private static final String QUEST_ID = "routes_for_the_watch";

    @Mock private QuestCatalogQuery questCatalog;
    @Mock private NpcQuestDirectory npcQuests;
    @Mock private PlayerQuestScopeQuery questScopeService;
    @Mock private DialogueDefinitionSource dialogueRepository;
    @Mock private SkillSnapshotQuery skillService;
    @Mock private QuestStatusQuery statusService;
    @Mock private EncounterStatusQuery encounterStatusService;

    private NpcQuestOfferQueryService offerQuery;

    @BeforeEach
    void setUp() {
        DialogueSelectionQueryService dialogues = new DialogueSelectionQueryService(
                new PlayerProgressConditionSource(skillService, statusService, encounterStatusService),
                dialogueRepository);
        offerQuery = new NpcQuestOfferQueryService(
                questCatalog, npcQuests, questScopeService, dialogues,
                new DialogueQuestMenuQueryService(dialogueRepository));
    }

    @Test
    void findOffers_ShouldReportLockedQuestUnlockOnlyWhenAllRequirementsPassForThisNpc() {
        // Arrange
        Quest quest = quest(QUEST_ID, Availability.DEFAULT,
                new CompletedQuestRequirement("supplies_for_the_watch"),
                new SkillLevelRequirement(SkillType.COMBAT, 3),
                new TalkToNpcRequirement(NPC_ID));
        givenQueryState(
                List.of(quest),
                Map.of(
                        QUEST_ID, QuestStatus.LOCKED,
                        "supplies_for_the_watch", QuestStatus.COMPLETED),
                List.of(new SkillSnapshot(3, 0, SkillType.COMBAT)),
                Set.of(QUEST_ID),
                List.of());

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).containsExactly(new NpcQuestOffer(
                NPC_ID, QUEST_ID, NpcQuestOfferAction.UNLOCK_AT_NPC));
        verify(statusService).allFor(PLAYER_ID);
        verify(skillService).snapshotsOf(PLAYER_ID);
        verify(encounterStatusService).allFor(PLAYER_ID);
    }

    @Test
    void findOffers_ShouldKeepLockedQuestHiddenWhenAnyRequirementFails() {
        // Arrange
        Quest wrongNpcQuest = quest("wrong_npc", Availability.DEFAULT,
                new TalkToNpcRequirement("miner"));
        Quest missingPrerequisiteQuest = quest("missing_prerequisite", Availability.DEFAULT,
                new CompletedQuestRequirement("unfinished"));
        Quest insufficientSkillQuest = quest("insufficient_skill", Availability.DEFAULT,
                new SkillLevelRequirement(SkillType.COMBAT, 4));
        givenQueryState(
                List.of(wrongNpcQuest, missingPrerequisiteQuest, insufficientSkillQuest),
                Map.of(
                        "wrong_npc", QuestStatus.LOCKED,
                        "missing_prerequisite", QuestStatus.LOCKED,
                        "insufficient_skill", QuestStatus.LOCKED),
                List.of(new SkillSnapshot(3, 0, SkillType.COMBAT)),
                Set.of("wrong_npc", "missing_prerequisite", "insufficient_skill"),
                List.of());

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers)
                .as("wrong NPC, incomplete quest and low skill must each fail the shared AND rules")
                .isEmpty();
    }

    @Test
    void findOffers_ShouldRespectCurrentQuestScopeAndDefaultAvailability() {
        // Arrange
        Quest inScope = quest("in_scope", Availability.DEFAULT);
        Quest outsideScope = quest("outside_scope", Availability.DEFAULT);
        Quest dialogueOnly = quest("dialogue_only", Availability.DIALOGUE);
        givenQueryState(
                List.of(inScope, outsideScope, dialogueOnly),
                Map.of(
                        "in_scope", QuestStatus.LOCKED,
                        "outside_scope", QuestStatus.LOCKED,
                        "dialogue_only", QuestStatus.LOCKED),
                List.of(),
                Set.of("in_scope", "dialogue_only"),
                List.of());

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).containsExactly(new NpcQuestOffer(
                NPC_ID, "in_scope", NpcQuestOfferAction.UNLOCK_AT_NPC));
    }

    @Test
    void findOffers_ShouldNotTreatMissingStatusAsLocked() {
        // Arrange
        Quest quest = quest(QUEST_ID, Availability.DEFAULT);
        givenQueryState(List.of(quest), Map.of(), List.of(), Set.of(QUEST_ID), List.of());

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers)
                .as("missing player data must not create an unlock offer")
                .isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = QuestStatus.class, names = {"ACTIVE", "READY", "COMPLETED"})
    void findOffers_ShouldNotTreatStartedOrFinishedQuestAsANewOffer(QuestStatus status) {
        // Arrange
        Quest quest = quest(QUEST_ID, Availability.DEFAULT);
        givenQueryState(
                List.of(quest), Map.of(QUEST_ID, status), List.of(), Set.of(QUEST_ID), List.of());

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).isEmpty();
    }

    @Test
    void findOffers_ShouldSeparateJournalAcceptanceFromNpcFallbackAcceptance() {
        // Arrange
        Quest quest = quest(QUEST_ID, Availability.DEFAULT);
        givenQueryState(
                List.of(quest),
                Map.of(QUEST_ID, QuestStatus.UNLOCKED),
                List.of(),
                Set.of(QUEST_ID),
                List.of());

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).containsExactly(
                new NpcQuestOffer(NPC_ID, QUEST_ID, NpcQuestOfferAction.ACCEPT_FROM_JOURNAL),
                new NpcQuestOffer(NPC_ID, QUEST_ID, NpcQuestOfferAction.ACCEPT_AT_NPC));
    }

    @Test
    void findOffers_ShouldKeepJournalActionButHideNpcFallbackWhenDialogueIsSelected() {
        // Arrange
        Quest quest = quest(QUEST_ID, Availability.DEFAULT);
        Dialogue selectedDialogue = new Dialogue("selected", "start", Map.of());
        givenQueryState(
                List.of(quest),
                Map.of(QUEST_ID, QuestStatus.UNLOCKED),
                List.of(),
                Set.of(QUEST_ID),
                List.of(selectedDialogue));

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).containsExactly(new NpcQuestOffer(
                NPC_ID, QUEST_ID, NpcQuestOfferAction.ACCEPT_FROM_JOURNAL));
    }

    @Test
    void findOffers_ShouldAllowNpcFallbackWhenConfiguredDialogueConditionsAreNotMet() {
        // Arrange
        Quest quest = quest(QUEST_ID, Availability.DEFAULT);
        Dialogue unavailableDialogue = new Dialogue(
                "after_completion",
                "start",
                Map.of(),
                List.of(new QuestCondition("prerequisite", QuestStatus.COMPLETED)),
                10);
        givenQueryState(
                List.of(quest),
                Map.of(QUEST_ID, QuestStatus.LOCKED, "prerequisite", QuestStatus.ACTIVE),
                List.of(),
                Set.of(QUEST_ID),
                List.of(unavailableDialogue));

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).containsExactly(new NpcQuestOffer(
                NPC_ID, QUEST_ID, NpcQuestOfferAction.UNLOCK_AT_NPC));
    }

    @Test
    void findOffers_ShouldReturnEmptyWhenSelectedDialogueHasNoJournalFallback() {
        // Arrange
        Quest quest = quest(QUEST_ID, Availability.DEFAULT);
        Dialogue selectedDialogue = new Dialogue("selected", "start", Map.of());
        givenQueryState(
                List.of(quest),
                Map.of(QUEST_ID, QuestStatus.LOCKED),
                List.of(),
                Set.of(QUEST_ID),
                List.of(selectedDialogue));

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers)
                .as("a selected conversation suppresses the direct NPC menu fallback")
                .isEmpty();
    }

    @Test
    void findOffers_ShouldReturnEachStatusActionOnceWithoutChangingQuestState() {
        // Arrange
        Quest quest = quest("repeatable", Availability.DEFAULT);
        givenQueryState(
                List.of(quest, quest),
                Map.of("repeatable", QuestStatus.UNLOCKED),
                List.of(),
                Set.of("repeatable"),
                List.of());

        // Act
        List<NpcQuestOffer> offers = offerQuery.findOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).containsExactly(
                new NpcQuestOffer(NPC_ID, "repeatable", NpcQuestOfferAction.ACCEPT_FROM_JOURNAL),
                new NpcQuestOffer(NPC_ID, "repeatable", NpcQuestOfferAction.ACCEPT_AT_NPC));
    }

    private void givenQueryState(
            List<Quest> candidateQuests,
            Map<String, QuestStatus> questStatuses,
            List<SkillSnapshot> skills,
            Set<String> visibleQuestIds,
            List<Dialogue> dialogues
    ) {
        when(npcQuests.offersFor(NPC_ID)).thenReturn(candidateQuests);
        candidateQuests.stream().distinct().forEach(quest ->
                lenient().when(questCatalog.getQuest(quest.id())).thenReturn(Optional.of(quest)));
        when(questScopeService.getCurrentQuestNames(PLAYER_ID)).thenReturn(visibleQuestIds);
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(dialogues);
        when(statusService.allFor(PLAYER_ID)).thenReturn(questStatuses);
        when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.copyOf(skills));
        when(encounterStatusService.allFor(PLAYER_ID)).thenReturn(Map.<String, EncounterStatus>of());
    }

    private static Quest quest(String id, Availability method, Requirement... requirements) {
        return Quest.builder()
                .id(id)
                .name(id)
                .method(method)
                .questType(QuestType.EXPLORATION)
                .requirements(List.of(requirements))
                .build();
    }
}
