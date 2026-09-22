package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestView;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.PlayerQuestScopeService;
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

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NpcQuestGuiServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("c7743396-04b5-43d8-b8af-dde343a48187");
    private static final String NPC_ID = "farmer";
    private static final String VISIBLE_QUEST = "supplies_for_the_watch";
    private static final String VISIBLE_QUEST_NAME = "Supplies for the Watch";
    private static final String OTHER_CAMPAIGN_QUEST = "foreign_campaign_supplies";
    private static final String OTHER_CAMPAIGN_QUEST_NAME = "Foreign Campaign Supplies";
    private static final String DELIVERY_QUEST = "deliver_barricade_supplies";
    private static final String DELIVERY_QUEST_NAME = "Deliver Barricade Supplies";

    @Mock
    private QuestProgressService progressService;
    @Mock
    private NpcRepository npcRepository;
    @Mock
    private QuestStatusCache statusCache;
    @Mock
    private QuestService questService;
    @Mock
    private PlayerQuestScopeService questScopeService;
    @Mock
    private SkillProgressionService skillService;
    @Mock
    private NpcQuestGuiMenu menu;

    private NpcQuestGuiService guiService;

    @BeforeEach
    void setUp() {
        guiService = new NpcQuestGuiService(
                progressService,
                npcRepository,
                statusCache,
                questService,
                questScopeService,
                skillService
        );
    }

    @Test
    void renderMenu_ShouldShowOnlyNpcQuestsInsideCurrentPlayerScope() {
        // Arrange
        Quest visibleQuest = quest(VISIBLE_QUEST, VISIBLE_QUEST_NAME);
        Quest otherCampaignQuest = quest(OTHER_CAMPAIGN_QUEST, OTHER_CAMPAIGN_QUEST_NAME);
        when(menu.getNpcId()).thenReturn(NPC_ID);
        when(statusCache.getAll(PLAYER_ID)).thenReturn(Map.of(
                VISIBLE_QUEST, QuestStatus.UNLOCKED,
                OTHER_CAMPAIGN_QUEST, QuestStatus.LOCKED
        ));
        when(skillService.getSkills(PLAYER_ID)).thenReturn(List.of());
        when(progressService.getQuestProgress(PLAYER_ID)).thenReturn(Map.of());
        when(questScopeService.getCurrentQuestNames(PLAYER_ID)).thenReturn(Set.of(VISIBLE_QUEST));
        when(questService.getEligibleOffers(NPC_ID))
                .thenReturn(List.of(visibleQuest, otherCampaignQuest));

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        ArgumentCaptor<List<QuestView>> offersCaptor = listCaptor();
        verify(menu).render(offersCaptor.capture());
        assertThat(offersCaptor.getValue())
                .as("NPC menu should intersect NPC assignments with the current campaign scope")
                .extracting(view -> view.quest().getName())
                .containsExactly(VISIBLE_QUEST_NAME);
        assertThat(offersCaptor.getValue().getFirst().status())
                .as("status should be resolved by the stable quest key")
                .isEqualTo(QuestStatus.UNLOCKED);
    }

    @Test
    void renderMenu_ShouldShowActiveDeliveryQuestWithoutTalkRequirement() {
        Quest deliveryQuest = questWithoutRequirements(DELIVERY_QUEST, DELIVERY_QUEST_NAME);
        when(menu.getNpcId()).thenReturn(NPC_ID);
        when(statusCache.getAll(PLAYER_ID)).thenReturn(Map.of(
                DELIVERY_QUEST, QuestStatus.ACTIVE
        ));
        when(skillService.getSkills(PLAYER_ID)).thenReturn(List.of());
        when(progressService.getQuestProgress(PLAYER_ID)).thenReturn(Map.of());
        when(questScopeService.getCurrentQuestNames(PLAYER_ID)).thenReturn(Set.of(DELIVERY_QUEST));
        when(questService.getEligibleOffers(NPC_ID)).thenReturn(List.of());
        when(questService.getDeliveryQuests(NPC_ID)).thenReturn(List.of(deliveryQuest));

        guiService.renderMenu(menu, PLAYER_ID);

        ArgumentCaptor<List<QuestView>> offersCaptor = listCaptor();
        verify(menu).render(offersCaptor.capture());
        assertThat(offersCaptor.getValue())
                .singleElement()
                .satisfies(view -> {
                    assertThat(view.quest().getId()).isEqualTo(DELIVERY_QUEST);
                    assertThat(view.status()).isEqualTo(QuestStatus.ACTIVE);
                });
    }

    private Quest quest(String questKey, String questName) {
        Requirement npcRequirement = new Requirement();
        npcRequirement.setType(RequirementType.TALK_TO_NPC);
        npcRequirement.setNpc(NPC_ID);

        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setName(questName);
        quest.setRequirements(List.of(npcRequirement));
        return quest;
    }

    private Quest questWithoutRequirements(String questKey, String questName) {
        Quest quest = new Quest();
        quest.setId(questKey);
        quest.setName(questName);
        quest.setRequirements(List.of());
        return quest;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private ArgumentCaptor<List<QuestView>> listCaptor() {
        return (ArgumentCaptor) ArgumentCaptor.forClass(List.class);
    }
}
