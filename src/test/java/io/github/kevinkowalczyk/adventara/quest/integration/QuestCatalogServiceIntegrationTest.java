package io.github.kevinkowalczyk.adventara.quest.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.registry.InMemoryQuestDefinitionSource;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Catalogue queries over the validated village-story definitions, with no Spring and no database. */
class QuestCatalogServiceIntegrationTest {

    private static final QuestId GATHER_TIMBER_QUEST_ID = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;
    private static final QuestId DEFEND_WATCH_QUEST_ID = QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID;
    private static final QuestId RETIRED_ERRAND_QUEST_ID = QuestDefinitionFixtures.RETIRED_ERRAND_QUEST_ID;
    private static final QuestId DELIVERY_QUEST_ID = QuestDefinitionFixtures.DELIVER_BARRICADE_SUPPLIES_QUEST_ID;

    private static final NpcId MINER_NPC_ID = NpcId.of("miner");
    private static final NpcId FARMER_NPC_ID = NpcId.of("farmer");
    private static final QuestId UNKNOWN_QUEST_ID = QuestId.of("unknown_quest");
    private static final NpcId UNKNOWN_NPC_ID = NpcId.of("unknown_npc");

    private final QuestCatalogService catalog = new QuestCatalogService(new InMemoryQuestDefinitionSource(
            QuestDefinitionFixtures.registry(QuestDefinitionFixtures.DAO_INTEGRATION_RESOURCES)));

    @Nested
    class GetQuest {

        @Test
        void resolvesKnownQuestsIncludingDeprecatedAndRejectsAnUnknownQuest() {
            // Act
            var defend = catalog.getQuest(QuestId.of(DEFEND_WATCH_QUEST_ID.value()));
            var retired = catalog.getQuest(QuestId.of(RETIRED_ERRAND_QUEST_ID.value()));
            var unknown = catalog.getQuest(UNKNOWN_QUEST_ID);

            // Assert
            assertThat(defend)
                    .get()
                    .extracting(Quest::name)
                    .isEqualTo("Defend the Village Watch");
            assertThat(retired).isPresent();
            assertThat(unknown).isEmpty();
        }

        @Test
        void exposesTheRequirementsOfTheYamlDefinition() {
            // Act
            var requirements = catalog.getQuest(QuestId.of(DEFEND_WATCH_QUEST_ID.value())).orElseThrow().requirements();

            // Assert
            assertThat(requirements)
                    .extracting(Object::getClass)
                    .containsExactly(CompletedQuestRequirement.class, TalkToNpcRequirement.class);
        }
    }

    @Nested
    class OffersFor {

        @Test
        void returnsTheQuestsOfferedByTheNpcAndNothingForAnUnknownOrMissingNpc() {
            // Act
            var miner = catalog.offersFor(MINER_NPC_ID);
            var farmer = catalog.offersFor(FARMER_NPC_ID);

            // Assert
            assertThat(miner)
                    .extracting(Quest::id)
                    .containsExactly(GATHER_TIMBER_QUEST_ID);
            assertThat(farmer)
                    .extracting(Quest::id)
                    .containsExactly(DEFEND_WATCH_QUEST_ID);
            assertThat(catalog.offersFor(UNKNOWN_NPC_ID)).isEmpty();
            assertThat(catalog.offersFor(null)).isEmpty();
        }
    }

    @Nested
    class DeliveriesFor {

        @Test
        void returnsTheQuestsWithDeliveryObjectivesForTheNpcAndNothingForOthers() {
            // Act
            var miner = catalog.deliveriesFor(MINER_NPC_ID);

            // Assert
            assertThat(miner)
                    .extracting(Quest::id)
                    .containsExactly(DELIVERY_QUEST_ID);
            assertThat(catalog.deliveriesFor(FARMER_NPC_ID)).isEmpty();
            assertThat(catalog.deliveriesFor(UNKNOWN_NPC_ID)).isEmpty();
            assertThat(catalog.deliveriesFor(null)).isEmpty();
        }
    }
}
