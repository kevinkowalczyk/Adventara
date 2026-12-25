package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignCatalogQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCard;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardAction;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestDetail;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestViewAssembler;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.TrackedQuests;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardItemCatalogQueryService;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryNpcCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestJournalServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestLogRepository statuses = new InMemoryQuestLogRepository();
    private final InMemoryCampaignLogRepository campaignStates = new InMemoryCampaignLogRepository();
    private final PlayerQuestScopeQuery scope = mock(PlayerQuestScopeQuery.class);

    private final QuestCatalogService catalog = InMemoryQuestDefinitions.catalogOf(List.of(
            quest("harvest"), quest("firewood"), quest("timber"), quest("defend"),
            quest("side_ready"), quest("side_active"),
            quest("npc_offer").toBuilder().requirements(List.of(new TalkToNpcRequirement(NpcId.of("farmer")))).build(),
            quest("secret").toBuilder().method(Availability.DIALOGUE).build()));

    private final QuestJournalService journal = new QuestJournalService(
            scope,
            new CampaignStateQueryService(campaignStates),
            new CampaignCatalogQueryService(new InMemoryCampaignRepository(List.of(
                    campaign("prologue", List.of("harvest", "firewood")),
                    campaign("alarm", List.of("timber", "defend", "npc_offer", "secret"))),
                    Set.of(QuestId.of("side_ready"), QuestId.of("side_active")))),
            playerId -> new CampaignGuidance(1, CampaignGuidanceState.NO_TRACKED_CAMPAIGN, Optional.empty(), List.of()),
            new QuestStatusQueryService(statuses),
            catalog,
            new QuestViewAssembler(
                    new QuestProgressService(statuses, catalog, new RecordingDomainEventPublisher()),
                    playerId -> List.of(),
                    new InMemoryNpcCatalog(InMemoryNpcCatalog.npc("farmer", "Farmer Elin"))),
            new RewardItemCatalogQueryService(java.util.Map::of));

    @BeforeEach
    void setUp() {
        Set<QuestId> standalone = Set.of(QuestId.of("side_ready"), QuestId.of("side_active"));
        Set<QuestId> allActive = new LinkedHashSet<>(List.of(
                QuestId.of("side_ready"), QuestId.of("side_active"), QuestId.of("harvest"), QuestId.of("firewood"), QuestId.of("timber"), QuestId.of("defend"), QuestId.of("npc_offer"), QuestId.of("secret")));
        lenient().when(scope.getAllActiveQuestIds(player)).thenReturn(allActive);
        lenient().when(scope.getStandaloneQuestIds()).thenReturn(standalone);
        lenient().when(scope.getTrackedCampaignQuestIds(player))
                .thenReturn(Set.of(QuestId.of("timber"), QuestId.of("defend"), QuestId.of("npc_offer"), QuestId.of("secret")));
        lenient().when(scope.getDialogueQuestIds(player)).thenReturn(Set.of());
        campaignStates.seed(player, CampaignId.of("alarm"), CampaignStatus.IN_PROGRESS);
        campaignStates.seedTracked(player, CampaignId.of("alarm"));

        statuses.put(player, QuestId.of("harvest"), QuestStatus.ACTIVE);
        statuses.put(player, QuestId.of("firewood"), QuestStatus.UNLOCKED);
        statuses.put(player, QuestId.of("timber"), QuestStatus.COMPLETED);
        statuses.put(player, QuestId.of("defend"), QuestStatus.ACTIVE);
        statuses.put(player, QuestId.of("side_ready"), QuestStatus.READY);
        statuses.put(player, QuestId.of("side_active"), QuestStatus.ACTIVE);
        statuses.put(player, QuestId.of("npc_offer"), QuestStatus.LOCKED);
        statuses.put(player, QuestId.of("secret"), QuestStatus.ACTIVE);
    }

    @Nested
    class Cards {

        @Test
        void listsReadyThenActiveQuestsWithTheTrackedCampaignFirst() {
            // Act
            List<QuestCard> cards = journal.cards(player, QuestJournalScope.EVERYTHING,
                    QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE);

            // Assert
            assertThat(cards).extracting(QuestCard::questId)
                    .containsExactly(QuestId.of("side_ready"), QuestId.of("defend"), QuestId.of("harvest"), QuestId.of("side_active"));
        }

        @Test
        void showsEachStatusOnItsOwnTab() {
            // Act
            var available = journal.cards(player, QuestJournalScope.EVERYTHING, QuestJournalTab.AVAILABLE, TrackedQuests.NONE);
            var locked = journal.cards(player, QuestJournalScope.EVERYTHING, QuestJournalTab.LOCKED, TrackedQuests.NONE);
            var completed = journal.cards(player, QuestJournalScope.EVERYTHING, QuestJournalTab.COMPLETED, TrackedQuests.NONE);

            // Assert
            assertThat(available).extracting(QuestCard::questId).containsExactly(QuestId.of("firewood"));
            assertThat(locked).extracting(QuestCard::questId).containsExactly(QuestId.of("npc_offer"));
            assertThat(completed).extracting(QuestCard::questId).containsExactly(QuestId.of("timber"));
        }

        @Test
        void restrictsTheScope() {
            // Act
            var story = journal.cards(player, QuestJournalScope.STORY, QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE);
            var allCampaigns = journal.cards(player, QuestJournalScope.ALL_CAMPAIGNS, QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE);
            var sideQuests = journal.cards(player, QuestJournalScope.SIDE_QUESTS, QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE);

            // Assert
            assertThat(story).extracting(QuestCard::questId).containsExactly(QuestId.of("defend"));
            assertThat(allCampaigns).extracting(QuestCard::questId).containsExactly(QuestId.of("defend"), QuestId.of("harvest"));
            assertThat(sideQuests).extracting(QuestCard::questId).containsExactly(QuestId.of("side_ready"), QuestId.of("side_active"));
        }

        @Test
        void showsDialogueQuestsOnlyOnceAccepted() {
            // Arrange
            lenient().when(scope.getDialogueQuestIds(player)).thenReturn(Set.of(QuestId.of("secret")));

            // Act
            var cards = journal.cards(player, QuestJournalScope.STORY, QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE);

            // Assert
            assertThat(cards).extracting(QuestCard::questId).containsExactly(QuestId.of("defend"), QuestId.of("secret"));
        }

        @Test
        void offersUntrackingForTrackedQuests() {
            // Act
            QuestCard defend = journal.cards(player, QuestJournalScope.STORY, QuestJournalTab.READY_AND_ACTIVE,
                    new TrackedQuests(Set.of(QuestId.of("defend")), Set.of())).getFirst();

            // Assert
            assertThat(defend.actions()).contains(QuestCardAction.UNTRACK);
            assertThat(defend.lore().plainLines()).first().isEqualTo("alarm name · Combat");
        }
    }

    @Nested
    class Detail {

        @Test
        void resolvesTheCampaignAndTheNpcContext() {
            // Act
            QuestDetail inJournal = journal.detail(player, QuestId.of("npc_offer"), TrackedQuests.NONE, Optional.empty()).orElseThrow();
            QuestDetail atNpc = journal.detail(player, QuestId.of("npc_offer"), TrackedQuests.NONE, Optional.of(NpcId.of("farmer"))).orElseThrow();
            var missing = journal.detail(player, QuestId.of("missing"), TrackedQuests.NONE, Optional.empty());

            // Assert
            assertThat(inJournal.campaign()).get().extracting(summary -> summary.campaignId()).isEqualTo(CampaignId.of("alarm"));
            assertThat(inJournal.primaryAction()).isEmpty();
            assertThat(atNpc.primaryAction()).contains(QuestCardAction.ACCEPT);
            assertThat(missing).isEmpty();
        }
    }

    private static Quest quest(String id) {
        return Quest.builder().id(QuestId.of(id)).name(id).questType(QuestType.FIGHTING).build();
    }

    private static Campaign campaign(String id, List<String> quests) {
        Campaign campaign = new Campaign();
        campaign.setId(CampaignId.of(id));
        campaign.setName(id + " name");
        campaign.setQuests(quests.stream().map(QuestId::of).toList());
        return campaign;
    }
}
