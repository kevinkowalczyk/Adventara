package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.minecraft.questmenu.filter.QuestScopeFilter;
import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestView;
import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestViewAssembler;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Availability;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.PlayerQuestScopeService;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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
    private QuestGuiMenu menu;

    private QuestGuiService guiService;

    @BeforeEach
    void setUp() {
        guiService = new QuestGuiService(
                questScopeService,
                statusCache,
                questService,
                new QuestViewAssembler(progressService, skillService, npcRepository)
        );
        when(statusCache.getAll(PLAYER_ID)).thenReturn(Map.of());
        when(progressService.getQuestProgress(PLAYER_ID)).thenReturn(Map.of());
        when(skillService.getSkills(PLAYER_ID)).thenReturn(java.util.List.of());
    }

    @Test
    void renderMenu_ShouldShowStandaloneAndTrackedCampaignQuestsByDefault() {
        // Arrange
        when(menu.getScopeFilter()).thenReturn(QuestScopeFilter.CURRENT);
        when(questScopeService.getCurrentQuestNames(PLAYER_ID))
                .thenReturn(Set.of(STANDALONE_QUEST, TRACKED_CAMPAIGN_QUEST));
        givenQuest(STANDALONE_QUEST);
        givenQuest(TRACKED_CAMPAIGN_QUEST);

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        assertThat(renderedQuestNames())
                .as("current scope should combine standalone quests with the tracked campaign")
                .containsExactlyInAnyOrder(STANDALONE_QUEST, TRACKED_CAMPAIGN_QUEST)
                .doesNotContain(OTHER_ACTIVE_CAMPAIGN_QUEST);
    }

    @Test
    void renderMenu_ShouldShowEveryPlayableQuestForAllActiveScope() {
        // Arrange
        when(menu.getScopeFilter()).thenReturn(QuestScopeFilter.ALL_ACTIVE);
        when(questScopeService.getAllActiveQuestNames(PLAYER_ID)).thenReturn(Set.of(
                STANDALONE_QUEST,
                TRACKED_CAMPAIGN_QUEST,
                OTHER_ACTIVE_CAMPAIGN_QUEST
        ));
        givenQuest(STANDALONE_QUEST);
        givenQuest(TRACKED_CAMPAIGN_QUEST);
        givenQuest(OTHER_ACTIVE_CAMPAIGN_QUEST);

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        assertThat(renderedQuestNames())
                .as("all-active scope should contain standalone and every playable campaign quest")
                .containsExactlyInAnyOrder(
                        STANDALONE_QUEST,
                        TRACKED_CAMPAIGN_QUEST,
                        OTHER_ACTIVE_CAMPAIGN_QUEST
                );
    }

    @Test
    void renderMenu_ShouldShowOnlyTrackedCampaignQuestsForCurrentCampaignScope() {
        // Arrange
        when(menu.getScopeFilter()).thenReturn(QuestScopeFilter.CURRENT_CAMPAIGN);
        when(questScopeService.getTrackedCampaignQuestNames(PLAYER_ID))
                .thenReturn(Set.of(TRACKED_CAMPAIGN_QUEST));
        givenQuest(TRACKED_CAMPAIGN_QUEST);

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        assertThat(renderedQuestNames())
                .as("current-campaign scope should exclude standalone and other campaign quests")
                .containsExactly(TRACKED_CAMPAIGN_QUEST);
    }

    @Test
    void renderMenu_ShouldShowEmptyViewWhenCurrentCampaignIsNotTracked() {
        // Arrange
        when(menu.getScopeFilter()).thenReturn(QuestScopeFilter.CURRENT_CAMPAIGN);
        when(questScopeService.getTrackedCampaignQuestNames(PLAYER_ID)).thenReturn(Set.of());

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        assertThat(renderedQuestNames())
                .as("current-campaign scope should remain valid when no campaign is tracked")
                .isEmpty();
    }

    @Test
    void renderMenu_ShouldShowOnlyStandaloneQuestsForStandaloneScope() {
        // Arrange
        when(menu.getScopeFilter()).thenReturn(QuestScopeFilter.STANDALONE);
        when(questScopeService.getStandaloneQuestNames()).thenReturn(Set.of(STANDALONE_QUEST));
        givenQuest(STANDALONE_QUEST);

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        assertThat(renderedQuestNames())
                .as("standalone scope should exclude every campaign quest")
                .containsExactly(STANDALONE_QUEST);
    }

    @Test
    void renderMenu_ShouldHideUnacceptedDialogueQuestAndShowAcceptedOne() {
        // Arrange
        when(menu.getScopeFilter()).thenReturn(QuestScopeFilter.CURRENT);
        when(questScopeService.getCurrentQuestNames(PLAYER_ID))
                .thenReturn(Set.of(STANDALONE_QUEST, "hidden_dialogue", "accepted_dialogue"));
        when(questScopeService.getDialogueQuestNames(PLAYER_ID))
                .thenReturn(Set.of("accepted_dialogue"));
        givenQuest(STANDALONE_QUEST);
        givenDialogueQuest("hidden_dialogue");
        givenDialogueQuest("accepted_dialogue");

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        assertThat(renderedQuestNames())
                .as("unaccepted dialogue quests should be absent from the quest menu")
                .containsExactlyInAnyOrder(STANDALONE_QUEST, "accepted_dialogue")
                .doesNotContain("hidden_dialogue");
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

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Set<String> renderedQuestNames() {
        ArgumentCaptor<java.util.List<QuestView>> viewsCaptor =
                (ArgumentCaptor) ArgumentCaptor.forClass(java.util.List.class);
        verify(menu).render(viewsCaptor.capture());
        return viewsCaptor.getValue().stream()
                .map(view -> view.quest().getId())
                .collect(java.util.stream.Collectors.toSet());
    }
}
