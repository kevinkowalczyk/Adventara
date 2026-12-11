package io.github.kevinkowalczyk.adventara.quest.bukkit.menu.npc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignCatalogQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.delivery.application.port.inbound.QuestDeliveryUseCase;
import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.NpcQuestDirectory;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.card.QuestCard;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.card.QuestCardAction;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.view.QuestViewAssembler;
import io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.TrackedQuests;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignStateStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryNpcCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestProgressStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NpcQuestMenuServiceTest {

    private static final NpcId NPC = NpcId.of("farmer");

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestLogRepository statuses = new InMemoryQuestLogRepository();
    private final PlayerQuestScopeQuery scope = mock(PlayerQuestScopeQuery.class);
    private final QuestDeliveryUseCase deliveries = mock(QuestDeliveryUseCase.class);
    private final List<Quest> offers = new ArrayList<>();
    private final List<Quest> deliveryQuests = new ArrayList<>();
    private final Map<String, Integer> carriedItems = new HashMap<>();

    private final Quest offer = Quest.builder().id(QuestId.of("offer")).name("Timber for the Barricades")
            .requirements(List.of(new TalkToNpcRequirement(NPC))).build();
    private final Quest foreign = Quest.builder().id(QuestId.of("foreign")).name("Foreign Campaign Supplies")
            .requirements(List.of(new TalkToNpcRequirement(NPC))).build();
    private final Quest delivery = Quest.builder().id(QuestId.of("firewood")).name("Firewood for Elin")
            .objectives(List.of(
                    new DeliveryObjective(ObjectiveKey.of("logs"), "Oak logs", NPC, "oak_log", 12),
                    new DeliveryObjective(ObjectiveKey.of("stone"), "Stone", NPC, "stone", 4),
                    new DeliveryObjective(ObjectiveKey.of("elsewhere"), "Coal", NpcId.of("miner"), "coal", 4)))
            .build();
    private final Quest secret = Quest.builder().id(QuestId.of("secret")).name("Secret").method(Availability.DIALOGUE).build();

    private final QuestCatalogService catalog =
            InMemoryQuestDefinitions.catalogOf(List.of(offer, foreign, delivery, secret));
    private final NpcQuestMenuService service = new NpcQuestMenuService(
            new QuestViewAssembler(
                    new QuestProgressService(new InMemoryQuestProgressStore(), catalog, new RecordingDomainEventPublisher()),
                    playerId -> List.of(),
                    new InMemoryNpcCatalog(InMemoryNpcCatalog.npc(NPC.value(), "Farmer Elin"))),
            new QuestStatusQueryService(statuses),
            catalog,
            new NpcQuestDirectory() {
                @Override
                public List<Quest> offersFor(NpcId npcId) {
                    return npcId.equals(NPC) ? offers : List.of();
                }

                @Override
                public List<Quest> deliveriesFor(NpcId npcId) {
                    return npcId.equals(NPC) ? deliveryQuests : List.of();
                }
            },
            scope,
            new CampaignStateQueryService(new InMemoryCampaignStateStore()),
            new CampaignCatalogQueryService(new InMemoryCampaignRepository(List.of(), Set.of())),
            (playerId, item) -> carriedItems.getOrDefault(item, 0),
            deliveries);

    @Nested
    class Cards {

        @Test
        void onlyShowsNpcQuestsInsideTheCurrentScope() {
            // Arrange
            offers.addAll(List.of(offer, foreign));
            statuses.put(player, QuestId.of("offer"), QuestStatus.LOCKED);
            statuses.put(player, QuestId.of("foreign"), QuestStatus.LOCKED);
            when(scope.getCurrentQuestIds(player)).thenReturn(Set.of(QuestId.of("offer")));

            // Act
            List<QuestCard> cards = service.cards(player, NPC, TrackedQuests.NONE);

            // Assert
            assertThat(cards).extracting(QuestCard::questId).containsExactly(QuestId.of("offer"));
            assertThat(cards.getFirst().actions())
                    .as("the talk requirement is met at this NPC, so the quest is accepted in one click")
                    .contains(QuestCardAction.ACCEPT);
        }

        @Test
        void showsActiveDeliveriesWithTheCarriedAmount() {
            // Arrange
            deliveryQuests.add(delivery);
            statuses.put(player, QuestId.of("firewood"), QuestStatus.ACTIVE);
            when(scope.getCurrentQuestIds(player)).thenReturn(Set.of(QuestId.of("firewood")));
            carriedItems.put("oak_log", 5);

            // Act
            QuestCard card = service.cards(player, NPC, TrackedQuests.NONE).getFirst();

            // Assert
            assertThat(card.actions()).contains(QuestCardAction.DELIVER);
            assertThat(card.lore().plainLines()).contains("You carry 5 / 12 Oak Log", "You carry 0 / 4 Stone")
                    .noneMatch(line -> line.startsWith("You carry") && line.contains("Coal"));
        }

        @Test
        void hidesUnacceptedDialogueOffersButKeepsAcceptedDeliveries() {
            // Arrange
            offers.add(secret);
            deliveryQuests.add(delivery.toBuilder().method(Availability.DIALOGUE).build());
            statuses.put(player, QuestId.of("secret"), QuestStatus.UNLOCKED);
            statuses.put(player, QuestId.of("firewood"), QuestStatus.ACTIVE);
            when(scope.getCurrentQuestIds(player)).thenReturn(Set.of(QuestId.of("secret"), QuestId.of("firewood")));
            when(scope.getDialogueQuestIds(player)).thenReturn(Set.of(QuestId.of("firewood")));

            // Act
            var cards = service.cards(player, NPC, TrackedQuests.NONE);

            // Assert
            assertThat(cards).extracting(QuestCard::questId).containsExactly(QuestId.of("firewood"));
        }
    }

    @Nested
    class Deliver {

        @Test
        void deliversEveryOpenObjectiveOfThisNpc() {
            // Arrange
            deliveryQuests.add(delivery);
            statuses.put(player, QuestId.of("firewood"), QuestStatus.ACTIVE);
            when(scope.getCurrentQuestIds(player)).thenReturn(Set.of(QuestId.of("firewood")));
            when(deliveries.deliver(player, NPC, QuestId.of("firewood"), ObjectiveKey.of("logs"))).thenReturn(DeliveryResult.SUCCESS);
            when(deliveries.deliver(player, NPC, QuestId.of("firewood"), ObjectiveKey.of("stone"))).thenReturn(DeliveryResult.NOT_ENOUGH_ITEMS);

            // Act
            Set<DeliveryResult> results = service.deliver(player, NPC, QuestId.of("firewood"));

            // Assert
            assertThat(results).containsExactly(DeliveryResult.SUCCESS, DeliveryResult.NOT_ENOUGH_ITEMS);
            verify(deliveries).deliver(player, NPC, QuestId.of("firewood"), ObjectiveKey.of("logs"));
            verify(deliveries).deliver(player, NPC, QuestId.of("firewood"), ObjectiveKey.of("stone"));
            verifyNoMoreInteractions(deliveries);
        }
    }
}
