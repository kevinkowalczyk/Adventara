package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.questplugin.minecraft.questmenu.filter.QuestScopeFilter;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestGuiServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("31a06076-84ba-43a0-92ea-f89cfbc47dd8");
    private static final String TRACKED_CAMPAIGN_ID = "ashwood_alarm";
    private static final String STANDALONE_QUEST = "A Lumberjack's Day";
    private static final String TRACKED_CAMPAIGN_QUEST = "Defend Ashwood";
    private static final String OTHER_ACTIVE_CAMPAIGN_QUEST = "Rebuild the Arsenal";

    @Mock
    private CampaignService campaignService;
    @Mock
    private CampaignRepository campaignRepository;
    @Mock
    private QuestStatusCache statusCache;
    @Mock
    private QuestService questService;
    @Mock
    private QuestProgressService progressService;
    @Mock
    private SkillProgressionService skillService;
    @Mock
    private QuestGuiMenu menu;

    private QuestGuiService guiService;

    @BeforeEach
    void setUp() {
        guiService = new QuestGuiService(
                campaignService,
                campaignRepository,
                statusCache,
                questService,
                progressService,
                skillService
        );
        when(statusCache.getAll(PLAYER_ID)).thenReturn(Map.of());
        when(progressService.getQuestProgress(PLAYER_ID)).thenReturn(Map.of());
        when(skillService.getSkills(PLAYER_ID)).thenReturn(java.util.List.of());
    }

    @Test
    void renderMenu_ShouldShowStandaloneAndTrackedCampaignQuestsByDefault() {
        // Arrange
        when(menu.getScopeFilter()).thenReturn(QuestScopeFilter.CURRENT);
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of(STANDALONE_QUEST));
        when(campaignService.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(TRACKED_CAMPAIGN_ID));
        when(campaignRepository.getQuestNames(TRACKED_CAMPAIGN_ID))
                .thenReturn(java.util.List.of(TRACKED_CAMPAIGN_QUEST));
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
        when(campaignService.getPlayableQuestNames(PLAYER_ID)).thenReturn(Set.of(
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
        when(campaignService.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(TRACKED_CAMPAIGN_ID));
        when(campaignRepository.getQuestNames(TRACKED_CAMPAIGN_ID))
                .thenReturn(java.util.List.of(TRACKED_CAMPAIGN_QUEST));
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
        when(campaignService.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.empty());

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
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of(STANDALONE_QUEST));
        givenQuest(STANDALONE_QUEST);

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        assertThat(renderedQuestNames())
                .as("standalone scope should exclude every campaign quest")
                .containsExactly(STANDALONE_QUEST);
    }

    private void givenQuest(String questName) {
        Quest quest = new Quest();
        quest.setName(questName);
        when(questService.getQuest(questName)).thenReturn(quest);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Set<String> renderedQuestNames() {
        ArgumentCaptor<Map> questsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(menu).render(
                questsCaptor.capture(),
                eq(Map.<String, QuestStatus>of()),
                eq(Map.<String, QuestProgress>of()),
                any(RequirementContext.class)
        );
        return ((Map<String, Quest>) questsCaptor.getValue()).keySet();
    }
}
