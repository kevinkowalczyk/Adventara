package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidance;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceAction;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceContact;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceState;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceStep;
import de.htwsaar.stl.adventara.campaign.application.port.PlayerQuestScopeService;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.quest.bukkit.menu.filter.QuestScopeFilter;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestJournalView;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestView;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestViewAssembler;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestGuiServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("31a06076-84ba-43a0-92ea-f89cfbc47dd8");
    private static final String STANDALONE_QUEST = "A Lumberjack's Day";
    private static final String TRACKED_CAMPAIGN_QUEST = "Defend Ashwood";
    private static final String OTHER_ACTIVE_CAMPAIGN_QUEST = "Rebuild the Arsenal";

    @Mock
    private PlayerQuestScopeService questScopeService;
    @Mock
    private QuestStatusCache statusCache;
    @Mock
    private QuestService questService;
    @Mock
    private QuestProgressService progressService;
    @Mock
    private SkillProgressionService skillService;
    @Mock
    private NpcRepository npcRepository;
    @Mock
    private CampaignGuidanceQuery guidanceQuery;

    private QuestGuiService guiService;

    @BeforeEach
    void setUp() {
        guiService = new QuestGuiService(
                questScopeService,
                statusCache,
                questService,
                new QuestViewAssembler(progressService, skillService, npcRepository),
                guidanceQuery
        );
        lenient().when(statusCache.getAll(PLAYER_ID)).thenReturn(Map.of());
        when(progressService.getQuestProgress(PLAYER_ID)).thenReturn(Map.of());
        when(skillService.getSkills(PLAYER_ID)).thenReturn(List.of());
        lenient().when(questScopeService.getDialogueQuestNames(PLAYER_ID)).thenReturn(Set.of());
        lenient().when(guidanceQuery.getGuidance(PLAYER_ID)).thenReturn(trackedGuidance());
    }

    @Test
    void createView_ShouldShowStandaloneAndTrackedCampaignQuestsByDefault() {
        // Arrange
        when(questScopeService.getCurrentQuestNames(PLAYER_ID))
                .thenReturn(Set.of(STANDALONE_QUEST, TRACKED_CAMPAIGN_QUEST));
        givenQuest(STANDALONE_QUEST);
        givenQuest(TRACKED_CAMPAIGN_QUEST);

        // Act
        QuestJournalView view = guiService.createView(PLAYER_ID, QuestScopeFilter.CURRENT);

        // Assert
        assertThat(questIds(view))
                .as("current scope combines standalone quests with the tracked campaign")
                .containsExactlyInAnyOrder(STANDALONE_QUEST, TRACKED_CAMPAIGN_QUEST)
                .doesNotContain(OTHER_ACTIVE_CAMPAIGN_QUEST);
        assertThat(view.guidanceCampaignId()).contains("ashwood");
    }

    @Test
    void createView_ShouldShowEveryPlayableQuestForAllActiveScope() {
        // Arrange
        when(questScopeService.getAllActiveQuestNames(PLAYER_ID)).thenReturn(Set.of(
                STANDALONE_QUEST,
                TRACKED_CAMPAIGN_QUEST,
                OTHER_ACTIVE_CAMPAIGN_QUEST
        ));
        givenQuest(STANDALONE_QUEST);
        givenQuest(TRACKED_CAMPAIGN_QUEST);
        givenQuest(OTHER_ACTIVE_CAMPAIGN_QUEST);

        // Act
        QuestJournalView view = guiService.createView(PLAYER_ID, QuestScopeFilter.ALL_ACTIVE);

        // Assert
        assertThat(questIds(view)).containsExactlyInAnyOrder(
                STANDALONE_QUEST,
                TRACKED_CAMPAIGN_QUEST,
                OTHER_ACTIVE_CAMPAIGN_QUEST
        );
        assertThat(view.guidanceCampaignId()).contains("ashwood");
    }

    @Test
    void createView_ShouldShowOnlyTrackedCampaignQuestsForCurrentCampaignScope() {
        // Arrange
        when(questScopeService.getTrackedCampaignQuestNames(PLAYER_ID))
                .thenReturn(Set.of(TRACKED_CAMPAIGN_QUEST));
        givenQuest(TRACKED_CAMPAIGN_QUEST);

        // Act
        QuestJournalView view = guiService.createView(PLAYER_ID, QuestScopeFilter.CURRENT_CAMPAIGN);

        // Assert
        assertThat(questIds(view)).containsExactly(TRACKED_CAMPAIGN_QUEST);
        assertThat(view.guidanceCampaignId()).contains("ashwood");
    }

    @Test
    void createView_ShouldShowEmptyViewWhenCurrentCampaignIsNotTracked() {
        // Arrange
        when(questScopeService.getTrackedCampaignQuestNames(PLAYER_ID)).thenReturn(Set.of());
        when(guidanceQuery.getGuidance(PLAYER_ID)).thenReturn(new CampaignGuidance(
                1, CampaignGuidanceState.NO_TRACKED_CAMPAIGN, Optional.empty(), List.of()));

        // Act
        QuestJournalView view = guiService.createView(PLAYER_ID, QuestScopeFilter.CURRENT_CAMPAIGN);

        // Assert
        assertThat(questIds(view)).isEmpty();
        assertThat(view.guidanceCampaignId()).isEmpty();
        assertThat(view.campaignGuidance().orElseThrow().statusText())
                .contains("Track an in-progress campaign");
    }

    @Test
    void createView_ShouldOmitCampaignGuidanceForStandaloneScope() {
        // Arrange
        when(questScopeService.getStandaloneQuestNames()).thenReturn(Set.of(STANDALONE_QUEST));
        givenQuest(STANDALONE_QUEST);

        // Act
        QuestJournalView view = guiService.createView(PLAYER_ID, QuestScopeFilter.STANDALONE);

        // Assert
        assertThat(questIds(view)).containsExactly(STANDALONE_QUEST);
        assertThat(view.guidanceCampaignId()).isEmpty();
        assertThat(view.campaignGuidance()).isEmpty();
        verify(guidanceQuery, never()).getGuidance(PLAYER_ID);
    }

    @Test
    void createView_ShouldKeepUnacceptedDialogueQuestHiddenWhileShowingSeparateGuidance() {
        // Arrange
        when(questScopeService.getCurrentQuestNames(PLAYER_ID))
                .thenReturn(Set.of(STANDALONE_QUEST, "hidden_dialogue", "accepted_dialogue"));
        when(questScopeService.getDialogueQuestNames(PLAYER_ID)).thenReturn(Set.of("accepted_dialogue"));
        givenQuest(STANDALONE_QUEST);
        givenDialogueQuest("hidden_dialogue");
        givenDialogueQuest("accepted_dialogue");
        when(guidanceQuery.getGuidance(PLAYER_ID)).thenReturn(dialogueGuidance());

        // Act
        QuestJournalView view = guiService.createView(PLAYER_ID, QuestScopeFilter.CURRENT);

        // Assert
        assertThat(questIds(view))
                .containsExactlyInAnyOrder(STANDALONE_QUEST, "accepted_dialogue")
                .doesNotContain("hidden_dialogue");
        assertThat(view.campaignGuidance().orElseThrow().orderedSteps())
                .containsExactly("Talk to \"Farmer Elin\" and accept \"Hidden Dialogue Quest\" in dialogue.");
    }

    @Test
    void createView_ShouldExplainJournalActionsForUnlockedActiveAndReadyQuests() {
        // Arrange
        when(questScopeService.getCurrentQuestNames(PLAYER_ID))
                .thenReturn(Set.of("unlocked", "active", "ready"));
        givenQuest("unlocked");
        givenQuest("active");
        givenQuest("ready");
        when(statusCache.getAll(PLAYER_ID)).thenReturn(Map.of(
                "unlocked", QuestStatus.UNLOCKED,
                "active", QuestStatus.ACTIVE,
                "ready", QuestStatus.READY
        ));

        // Act
        QuestJournalView view = guiService.createView(PLAYER_ID, QuestScopeFilter.CURRENT);

        // Assert
        assertThat(viewFor(view, "unlocked").journalActionText())
                .contains("Left click in your Quest Journal to accept this quest.");
        assertThat(viewFor(view, "active").journalActionText())
                .contains("Complete the objectives to finish this quest.");
        assertThat(viewFor(view, "ready").journalActionText())
                .contains("Left click in your Quest Journal to complete this quest and claim its rewards.");
    }

    private Set<String> questIds(QuestJournalView view) {
        return view.quests().stream().map(questView -> questView.quest().getId())
                .collect(Collectors.toSet());
    }

    private QuestView viewFor(QuestJournalView view, String questId) {
        return view.quests().stream()
                .filter(questView -> questView.quest().getId().equals(questId))
                .findFirst()
                .orElseThrow();
    }

    private void givenQuest(String questKey) {
        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setName("Display name for " + questKey);
        when(questService.getQuest(questKey)).thenReturn(quest);
    }

    private void givenDialogueQuest(String questKey) {
        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setName("Display name for " + questKey);
        quest.setMethod(Availability.DIALOGUE);
        when(questService.getQuest(questKey)).thenReturn(quest);
    }

    private CampaignGuidance trackedGuidance() {
        return new CampaignGuidance(1, CampaignGuidanceState.AVAILABLE,
                Optional.of("ashwood"), List.of());
    }

    private CampaignGuidance dialogueGuidance() {
        CampaignGuidanceStep step = new CampaignGuidanceStep(
                "hidden_dialogue",
                "Hidden Dialogue Quest",
                CampaignGuidanceAction.ACCEPT_IN_DIALOGUE,
                Optional.of(new CampaignGuidanceContact("farmer-elin", "Farmer Elin")),
                List.of()
        );
        return new CampaignGuidance(1, CampaignGuidanceState.AVAILABLE,
                Optional.of("ashwood"), List.of(step));
    }
}
