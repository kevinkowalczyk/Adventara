package io.github.kevinkowalczyk.adventara.quest.bukkit.menu.journal;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardItemCatalogQueryService;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignCatalogQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.card.QuestCard;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.card.QuestCardAction;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.card.QuestDetail;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.view.QuestViewAssembler;
import io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.TrackedQuests;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignStateStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryNpcCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestProgressStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestStatusStore;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuestJournalServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestStatusStore statuses = new InMemoryQuestStatusStore();
    private final InMemoryCampaignStateStore campaignStates = new InMemoryCampaignStateStore();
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
                    new QuestProgressService(new InMemoryQuestProgressStore(), catalog, new RecordingDomainEventPublisher()),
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
        campaignStates.setTrackedCampaign(player, CampaignId.of("alarm"));

        statuses.put(player, QuestId.of("harvest"), QuestStatus.ACTIVE);
        statuses.put(player, QuestId.of("firewood"), QuestStatus.UNLOCKED);
        statuses.put(player, QuestId.of("timber"), QuestStatus.COMPLETED);
        statuses.put(player, QuestId.of("defend"), QuestStatus.ACTIVE);
        statuses.put(player, QuestId.of("side_ready"), QuestStatus.READY);
        statuses.put(player, QuestId.of("side_active"), QuestStatus.ACTIVE);
        statuses.put(player, QuestId.of("npc_offer"), QuestStatus.LOCKED);
        statuses.put(player, QuestId.of("secret"), QuestStatus.ACTIVE);
    }

    @Test
    void cards_ShouldListReadyThenActiveQuestsWithTheTrackedCampaignFirst() {
        List<QuestCard> cards = journal.cards(player, QuestJournalScope.EVERYTHING,
                QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE);

        assertThat(cards).extracting(QuestCard::questId)
                .containsExactly(QuestId.of("side_ready"), QuestId.of("defend"), QuestId.of("harvest"), QuestId.of("side_active"));
    }

    @Test
    void cards_ShouldShowEachStatusOnItsOwnTab() {
        assertThat(journal.cards(player, QuestJournalScope.EVERYTHING, QuestJournalTab.AVAILABLE, TrackedQuests.NONE))
                .extracting(QuestCard::questId).containsExactly(QuestId.of("firewood"));
        assertThat(journal.cards(player, QuestJournalScope.EVERYTHING, QuestJournalTab.LOCKED, TrackedQuests.NONE))
                .extracting(QuestCard::questId).containsExactly(QuestId.of("npc_offer"));
        assertThat(journal.cards(player, QuestJournalScope.EVERYTHING, QuestJournalTab.COMPLETED, TrackedQuests.NONE))
                .extracting(QuestCard::questId).containsExactly(QuestId.of("timber"));
    }

    @Test
    void cards_ShouldRestrictTheScope() {
        assertThat(journal.cards(player, QuestJournalScope.STORY, QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE))
                .extracting(QuestCard::questId).containsExactly(QuestId.of("defend"));
        assertThat(journal.cards(player, QuestJournalScope.ALL_CAMPAIGNS, QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE))
                .extracting(QuestCard::questId).containsExactly(QuestId.of("defend"), QuestId.of("harvest"));
        assertThat(journal.cards(player, QuestJournalScope.SIDE_QUESTS, QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE))
                .extracting(QuestCard::questId).containsExactly(QuestId.of("side_ready"), QuestId.of("side_active"));
    }

    @Test
    void cards_ShouldShowDialogueQuestsOnlyOnceAccepted() {
        lenient().when(scope.getDialogueQuestIds(player)).thenReturn(Set.of(QuestId.of("secret")));

        assertThat(journal.cards(player, QuestJournalScope.STORY, QuestJournalTab.READY_AND_ACTIVE, TrackedQuests.NONE))
                .extracting(QuestCard::questId).containsExactly(QuestId.of("defend"), QuestId.of("secret"));
    }

    @Test
    void cards_ShouldOfferUntrackingForTrackedQuests() {
        QuestCard defend = journal.cards(player, QuestJournalScope.STORY, QuestJournalTab.READY_AND_ACTIVE, new TrackedQuests(Set.of(QuestId.of("defend")), Set.of())).getFirst();

        assertThat(defend.actions()).contains(QuestCardAction.UNTRACK);
        assertThat(defend.lore().plainLines()).first().isEqualTo("alarm name · Combat");
    }

    @Test
    void detail_ShouldResolveTheCampaignAndTheNpcContext() {
        QuestDetail inJournal = journal.detail(player, QuestId.of("npc_offer"), TrackedQuests.NONE, Optional.empty()).orElseThrow();
        QuestDetail atNpc = journal.detail(player, QuestId.of("npc_offer"), TrackedQuests.NONE, Optional.of(NpcId.of("farmer"))).orElseThrow();

        assertThat(inJournal.campaign()).get().extracting(summary -> summary.campaignId()).isEqualTo(CampaignId.of("alarm"));
        assertThat(inJournal.primaryAction()).isEmpty();
        assertThat(atNpc.primaryAction()).contains(QuestCardAction.ACCEPT);
        assertThat(journal.detail(player, QuestId.of("missing"), TrackedQuests.NONE, Optional.empty())).isEmpty();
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
