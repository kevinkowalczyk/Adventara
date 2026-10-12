package de.htwsaar.stl.adventara.quest.bukkit.menu.npc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignCatalogQueryService;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignStateQueryService;
import de.htwsaar.stl.adventara.delivery.application.port.inbound.QuestDeliveryUseCase;
import de.htwsaar.stl.adventara.delivery.domain.DeliveryResult;
import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestDirectory;
import de.htwsaar.stl.adventara.quest.application.service.QuestCatalogService;
import de.htwsaar.stl.adventara.quest.application.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.application.service.QuestStatusQueryService;
import de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestCard;
import de.htwsaar.stl.adventara.quest.bukkit.menu.card.QuestCardAction;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestViewAssembler;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.TrackedQuests;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.testsupport.InMemoryCampaignRepository;
import de.htwsaar.stl.adventara.testsupport.InMemoryCampaignStateStore;
import de.htwsaar.stl.adventara.testsupport.InMemoryNpcCatalog;
import de.htwsaar.stl.adventara.testsupport.InMemoryQuestDefinitions;
import de.htwsaar.stl.adventara.testsupport.InMemoryQuestProgressStore;
import de.htwsaar.stl.adventara.testsupport.InMemoryQuestStatusStore;
import de.htwsaar.stl.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NpcQuestMenuServiceTest {

    private static final String NPC = "farmer";

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestStatusStore statuses = new InMemoryQuestStatusStore();
    private final PlayerQuestScopeQuery scope = mock(PlayerQuestScopeQuery.class);
    private final QuestDeliveryUseCase deliveries = mock(QuestDeliveryUseCase.class);
    private final List<Quest> offers = new ArrayList<>();
    private final List<Quest> deliveryQuests = new ArrayList<>();
    private final Map<String, Integer> carried = new HashMap<>();

    private final Quest offer = Quest.builder().id("offer").name("Timber for the Barricades")
            .requirements(List.of(new TalkToNpcRequirement(NPC))).build();
    private final Quest foreign = Quest.builder().id("foreign").name("Foreign Campaign Supplies")
            .requirements(List.of(new TalkToNpcRequirement(NPC))).build();
    private final Quest delivery = Quest.builder().id("firewood").name("Firewood for Elin")
            .objectives(List.of(
                    new DeliveryObjective("logs", "Oak logs", NPC, "oak_log", 12),
                    new DeliveryObjective("stone", "Stone", NPC, "stone", 4),
                    new DeliveryObjective("elsewhere", "Coal", "miner", "coal", 4)))
            .build();
    private final Quest secret = Quest.builder().id("secret").name("Secret").method(Availability.DIALOGUE).build();

    private final QuestCatalogService catalog =
            InMemoryQuestDefinitions.catalogOf(List.of(offer, foreign, delivery, secret));
    private final NpcQuestMenuService service = new NpcQuestMenuService(
            new QuestViewAssembler(
                    new QuestProgressService(new InMemoryQuestProgressStore(), catalog, new RecordingDomainEventPublisher()),
                    playerId -> List.of(),
                    new InMemoryNpcCatalog(InMemoryNpcCatalog.npc(NPC, "Farmer Elin"))),
            new QuestStatusQueryService(statuses),
            catalog,
            new NpcQuestDirectory() {
                @Override
                public List<Quest> offersFor(String npcId) {
                    return npcId.equals(NPC) ? offers : List.of();
                }

                @Override
                public List<Quest> deliveriesFor(String npcId) {
                    return npcId.equals(NPC) ? deliveryQuests : List.of();
                }
            },
            scope,
            new CampaignStateQueryService(new InMemoryCampaignStateStore()),
            new CampaignCatalogQueryService(new InMemoryCampaignRepository(List.of(), Set.of())),
            (playerId, item) -> carried.getOrDefault(item, 0),
            deliveries);

    @Test
    void cards_ShouldOnlyShowNpcQuestsInsideTheCurrentScope() {
        offers.addAll(List.of(offer, foreign));
        statuses.put(player, "offer", QuestStatus.LOCKED);
        statuses.put(player, "foreign", QuestStatus.LOCKED);
        when(scope.getCurrentQuestNames(player)).thenReturn(Set.of("offer"));

        List<QuestCard> cards = service.cards(player, NPC, TrackedQuests.NONE);

        assertThat(cards).extracting(QuestCard::questId).containsExactly("offer");
        assertThat(cards.getFirst().actions())
                .as("the talk requirement is met at this NPC, so the quest is accepted in one click")
                .contains(QuestCardAction.ACCEPT);
    }

    @Test
    void cards_ShouldShowActiveDeliveriesWithTheCarriedAmount() {
        deliveryQuests.add(delivery);
        statuses.put(player, "firewood", QuestStatus.ACTIVE);
        when(scope.getCurrentQuestNames(player)).thenReturn(Set.of("firewood"));
        carried.put("oak_log", 5);

        QuestCard card = service.cards(player, NPC, TrackedQuests.NONE).getFirst();

        assertThat(card.actions()).contains(QuestCardAction.DELIVER);
        assertThat(card.lore().plainLines()).contains("You carry 5 / 12 Oak Log", "You carry 0 / 4 Stone")
                .noneMatch(line -> line.startsWith("You carry") && line.contains("Coal"));
    }

    @Test
    void cards_ShouldHideUnacceptedDialogueOffersButKeepAcceptedDeliveries() {
        offers.add(secret);
        deliveryQuests.add(delivery.toBuilder().method(Availability.DIALOGUE).build());
        statuses.put(player, "secret", QuestStatus.UNLOCKED);
        statuses.put(player, "firewood", QuestStatus.ACTIVE);
        when(scope.getCurrentQuestNames(player)).thenReturn(Set.of("secret", "firewood"));
        when(scope.getDialogueQuestNames(player)).thenReturn(Set.of("firewood"));

        assertThat(service.cards(player, NPC, TrackedQuests.NONE)).extracting(QuestCard::questId).containsExactly("firewood");
    }

    @Test
    void deliver_ShouldDeliverEveryOpenObjectiveOfThisNpc() {
        deliveryQuests.add(delivery);
        statuses.put(player, "firewood", QuestStatus.ACTIVE);
        when(scope.getCurrentQuestNames(player)).thenReturn(Set.of("firewood"));
        when(deliveries.deliver(player, NPC, "firewood", "logs")).thenReturn(DeliveryResult.SUCCESS);
        when(deliveries.deliver(player, NPC, "firewood", "stone")).thenReturn(DeliveryResult.NOT_ENOUGH_ITEMS);

        Set<DeliveryResult> results = service.deliver(player, NPC, "firewood");

        assertThat(results).containsExactly(DeliveryResult.SUCCESS, DeliveryResult.NOT_ENOUGH_ITEMS);
        verify(deliveries).deliver(player, NPC, "firewood", "logs");
        verify(deliveries).deliver(player, NPC, "firewood", "stone");
        verifyNoMoreInteractions(deliveries);
    }
}
