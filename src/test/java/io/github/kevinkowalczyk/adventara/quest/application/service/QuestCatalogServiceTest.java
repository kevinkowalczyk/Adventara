package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestCatalogServiceTest {

    private static final QuestId OFFERED_QUEST_ID = QuestId.of("offered_quest");
    private static final QuestId DELIVERY_QUEST_ID = QuestId.of("delivery_quest");
    private static final QuestId RETIRED_QUEST_ID = QuestId.of("retired_quest");
    private static final NpcId NPC_ID = NpcId.of("miner");

    private QuestCatalogService catalog;

    @BeforeEach
    void setUp() {
        Map<QuestId, Quest> quests = Stream.of(
                        quest(OFFERED_QUEST_ID.value(), List.of(), List.of(new TalkToNpcRequirement(NPC_ID)), false),
                        quest(DELIVERY_QUEST_ID.value(),
                                List.of(new DeliveryObjective(ObjectiveKey.of("logs"), "Deliver logs", NPC_ID, "oak_log", 3)),
                                List.of(), false),
                        quest(RETIRED_QUEST_ID.value(), List.of(), List.of(new TalkToNpcRequirement(NPC_ID)), true))
                .collect(Collectors.toMap(Quest::id, Function.identity()));
        catalog = new QuestCatalogService(() -> quests);
    }

    @Nested
    class AllQuests {

        @Test
        void includesDeprecatedQuests() {
            // Act
            var quests = catalog.allQuests();

            // Assert
            assertThat(quests)
                    .containsOnlyKeys(OFFERED_QUEST_ID, DELIVERY_QUEST_ID, RETIRED_QUEST_ID);
        }
    }

    @Nested
    class PlayableQuests {

        @Test
        void excludesDeprecatedQuests() {
            // Act
            var quests = catalog.playableQuests();

            // Assert
            assertThat(quests).containsOnlyKeys(OFFERED_QUEST_ID, DELIVERY_QUEST_ID);
        }
    }

    @Nested
    class GetQuest {

        @Test
        void resolvesKnownKeysAndTreatsUnknownOrNullKeysAsAbsent() {
            // Act
            var retired = catalog.getQuest(RETIRED_QUEST_ID);
            var unknown = catalog.getQuest(QuestId.of("unknown_quest"));
            var nullKey = catalog.getQuest(null);

            // Assert
            assertThat(retired).isPresent();
            assertThat(unknown).isEmpty();
            assertThat(nullKey).isEmpty();
        }
    }

    @Nested
    class OffersFor {

        @Test
        void indexesPlayableTalkToNpcQuestsOnly() {
            // Act
            var offers = catalog.offersFor(NPC_ID);
            var unknownNpcOffers = catalog.offersFor(NpcId.of("unknown_npc"));
            var nullNpcOffers = catalog.offersFor(null);

            // Assert
            assertThat(offers)
                    .extracting(Quest::id)
                    .containsExactly(OFFERED_QUEST_ID);
            assertThat(unknownNpcOffers).isEmpty();
            assertThat(nullNpcOffers).isEmpty();
        }
    }

    @Nested
    class DeliveriesFor {

        @Test
        void indexesQuestsByDeliveryNpc() {
            // Act
            var deliveries = catalog.deliveriesFor(NPC_ID);
            var nullNpcDeliveries = catalog.deliveriesFor(null);

            // Assert
            assertThat(deliveries)
                    .extracting(Quest::id)
                    .containsExactly(DELIVERY_QUEST_ID);
            assertThat(nullNpcDeliveries).isEmpty();
        }
    }

    @Nested
    class CatalogViews {

        @Test
        void areUnmodifiable() {
            // Act & Assert
            assertThatThrownBy(() -> catalog.allQuests().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> catalog.playableQuests().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> catalog.offersFor(NPC_ID).clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    private Quest quest(
            String key,
            List<Objective> objectives,
            List<Requirement> requirements,
            boolean deprecated
    ) {
        return Quest.builder()
                .id(QuestId.of(key))
                .name(key)
                .questType(QuestType.FARMING)
                .objectives(objectives)
                .requirements(requirements)
                .deprecated(deprecated)
                .build();
    }
}
