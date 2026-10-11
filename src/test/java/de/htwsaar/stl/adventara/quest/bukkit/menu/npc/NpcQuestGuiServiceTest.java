package de.htwsaar.stl.adventara.quest.bukkit.menu.npc;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import de.htwsaar.stl.adventara.npc.application.port.inbound.NpcCatalogQuery;
import de.htwsaar.stl.adventara.testsupport.InMemoryNpcCatalog;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestViewAssembler;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestDirectory;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillSnapshotQuery;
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
    private static final String FIRST_DELIVERY_OBJECTIVE = "deliver_oak_logs";
    private static final String SECOND_DELIVERY_OBJECTIVE = "deliver_stone";

    @Mock
    private QuestProgressQuery progressQuery;
    private final NpcCatalogQuery npcRepository = new InMemoryNpcCatalog();
    @Mock
    private QuestStatusQuery statusQuery;
    @Mock
    private NpcQuestDirectory npcQuests;
    @Mock
    private PlayerQuestScopeQuery questScopeService;
    @Mock
    private SkillSnapshotQuery skillService;
    @Mock
    private NpcQuestGuiMenu menu;

    private NpcQuestGuiService guiService;

    @BeforeEach
    void setUp() {
        guiService = new NpcQuestGuiService(
                new QuestViewAssembler(progressQuery, skillService, npcRepository),
                statusQuery,
                npcQuests,
                questScopeService
        );
    }

    @Test
    void renderMenu_ShouldShowOnlyNpcQuestsInsideCurrentPlayerScope() {
        // Arrange
        Quest visibleQuest = quest(VISIBLE_QUEST, VISIBLE_QUEST_NAME);
        Quest otherCampaignQuest = quest(OTHER_CAMPAIGN_QUEST, OTHER_CAMPAIGN_QUEST_NAME);
        when(menu.getNpcId()).thenReturn(NPC_ID);
        when(statusQuery.allFor(PLAYER_ID)).thenReturn(Map.of(
                VISIBLE_QUEST, QuestStatus.UNLOCKED,
                OTHER_CAMPAIGN_QUEST, QuestStatus.LOCKED
        ));
        when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.of());
        when(progressQuery.allProgressOf(PLAYER_ID)).thenReturn(Map.of());
        when(questScopeService.getCurrentQuestNames(PLAYER_ID)).thenReturn(Set.of(VISIBLE_QUEST));
        when(npcQuests.offersFor(NPC_ID))
                .thenReturn(List.of(visibleQuest, otherCampaignQuest));

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        ArgumentCaptor<List<NpcQuestMenuEntry>> offersCaptor = listCaptor();
        verify(menu).render(offersCaptor.capture());
        assertThat(offersCaptor.getValue())
                .as("NPC menu should intersect NPC assignments with the current campaign scope")
                .extracting(entry -> entry.view().quest().name())
                .containsExactly(VISIBLE_QUEST_NAME);
        assertThat(offersCaptor.getValue().getFirst().view().status())
                .as("status should be resolved by the stable quest key")
                .isEqualTo(QuestStatus.UNLOCKED);
        assertThat(offersCaptor.getValue().getFirst().action())
                .isEqualTo(new NpcMenuAction.QuestInteraction(VISIBLE_QUEST));
    }

    @Test
    void renderMenu_ShouldShowActiveDeliveryQuestWithoutTalkRequirement() {
        // Arrange
        Quest deliveryQuest = questWithoutRequirements(DELIVERY_QUEST, DELIVERY_QUEST_NAME);
        when(menu.getNpcId()).thenReturn(NPC_ID);
        when(statusQuery.allFor(PLAYER_ID)).thenReturn(Map.of(
                DELIVERY_QUEST, QuestStatus.ACTIVE
        ));
        when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.of());
        when(progressQuery.allProgressOf(PLAYER_ID)).thenReturn(Map.of());
        when(questScopeService.getCurrentQuestNames(PLAYER_ID)).thenReturn(Set.of(DELIVERY_QUEST));
        when(npcQuests.offersFor(NPC_ID)).thenReturn(List.of());
        when(npcQuests.deliveriesFor(NPC_ID)).thenReturn(List.of(deliveryQuest));

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        ArgumentCaptor<List<NpcQuestMenuEntry>> offersCaptor = listCaptor();
        verify(menu).render(offersCaptor.capture());
        assertThat(offersCaptor.getValue())
                .as("an active delivery quest should be available in its NPC menu")
                .singleElement()
                .satisfies(entry -> {
                    assertThat(entry.view().quest().id())
                            .as("delivery entry should reference the active quest")
                            .isEqualTo(DELIVERY_QUEST);
                    assertThat(entry.view().status())
                            .as("delivery quest should retain its active status")
                            .isEqualTo(QuestStatus.ACTIVE);
                    assertThat(entry.action())
                            .as("delivery objectives should remain actionable")
                            .isEqualTo(
                            new NpcMenuAction.ItemDelivery(
                                    DELIVERY_QUEST,
                                    List.of(FIRST_DELIVERY_OBJECTIVE, SECOND_DELIVERY_OBJECTIVE)
                            )
                    );
                });
    }

    @Test
    void renderMenu_ShouldHideUnacceptedDialogueOfferAndShowAcceptedDelivery() {
        // Arrange
        Quest dialogueOffer = quest("hidden_dialogue", "Hidden Dialogue Quest").toBuilder()
                .method(Availability.DIALOGUE)
                .build();
        Quest acceptedDelivery = questWithoutRequirements(DELIVERY_QUEST, DELIVERY_QUEST_NAME).toBuilder()
                .method(Availability.DIALOGUE)
                .build();
        when(menu.getNpcId()).thenReturn(NPC_ID);
        when(statusQuery.allFor(PLAYER_ID)).thenReturn(Map.of(
                "hidden_dialogue", QuestStatus.UNLOCKED,
                DELIVERY_QUEST, QuestStatus.ACTIVE));
        when(skillService.snapshotsOf(PLAYER_ID)).thenReturn(List.of());
        when(progressQuery.allProgressOf(PLAYER_ID)).thenReturn(Map.of());
        when(questScopeService.getCurrentQuestNames(PLAYER_ID))
                .thenReturn(Set.of("hidden_dialogue", DELIVERY_QUEST));
        when(questScopeService.getDialogueQuestNames(PLAYER_ID))
                .thenReturn(Set.of(DELIVERY_QUEST));
        when(npcQuests.offersFor(NPC_ID)).thenReturn(List.of(dialogueOffer));
        when(npcQuests.deliveriesFor(NPC_ID)).thenReturn(List.of(acceptedDelivery));

        // Act
        guiService.renderMenu(menu, PLAYER_ID);

        // Assert
        ArgumentCaptor<List<NpcQuestMenuEntry>> offersCaptor = listCaptor();
        verify(menu).render(offersCaptor.capture());
        assertThat(offersCaptor.getValue())
                .as("NPC menu should hide dialogue offers until accepted while retaining deliveries")
                .extracting(entry -> entry.view().quest().id())
                .containsExactly(DELIVERY_QUEST);
    }

    private Quest quest(String questKey, String questName) {
        Requirement npcRequirement = new TalkToNpcRequirement(NPC_ID);

        return Quest.builder()
                .id(questKey)
                .name(questName)
                .requirements(List.of(npcRequirement))
                .build();
    }

    private Quest questWithoutRequirements(String questKey, String questName) {
        return Quest.builder()
                .id(questKey)
                .name(questName)
                .requirements(List.of())
                .objectives(List.of(
                        deliveryObjective(FIRST_DELIVERY_OBJECTIVE),
                        deliveryObjective(SECOND_DELIVERY_OBJECTIVE)))
                .build();
    }

    private Objective deliveryObjective(String objectiveKey) {
        return new DeliveryObjective(objectiveKey, "Deliver items", NPC_ID, "oak_log", 1);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private ArgumentCaptor<List<NpcQuestMenuEntry>> listCaptor() {
        return (ArgumentCaptor) ArgumentCaptor.forClass(List.class);
    }
}
