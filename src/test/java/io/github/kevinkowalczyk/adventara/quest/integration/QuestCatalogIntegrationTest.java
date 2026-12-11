package io.github.kevinkowalczyk.adventara.quest.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.list;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.registry.InMemoryQuestDefinitionSource;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Verifies the quest catalogue with the validated village-story definitions. The fixture quests
 * include a retired definition to cover the split between playable and deprecated quest views.
 */
class QuestCatalogIntegrationTest {

    private static final ObjectiveKey DELIVERY_OBJECTIVE_KEY = ObjectiveKey.of("barricade_supplies");
    private static final NpcId DELIVERY_NPC_ID = NpcId.of("miner");
    private static final String DELIVERY_ITEM = "oak_log";

    private final QuestCatalogQuery catalog = new QuestCatalogService(new InMemoryQuestDefinitionSource(
            QuestDefinitionFixtures.registry(QuestDefinitionFixtures.DAO_INTEGRATION_RESOURCES)));

    @Nested
    class AllQuests {

        @Test
        void exposesEveryValidatedYamlDefinition() {
            // Act
            var quests = catalog.allQuests();

            // Assert
            assertThat(quests)
                    .containsOnlyKeys(
                            QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID,
                            QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID,
                            QuestDefinitionFixtures.RETIRED_ERRAND_QUEST_ID,
                            QuestDefinitionFixtures.DISCOVER_ANCIENT_CITY_QUEST_ID,
                            QuestDefinitionFixtures.DELIVER_BARRICADE_SUPPLIES_QUEST_ID
                    )
                    .extractingByKey(QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID)
                    .extracting(Quest::name)
                    .isEqualTo("Defend the Village Watch");
        }
    }

    @Nested
    class PlayableQuests {

        @Test
        void excludesDeprecatedYamlDefinitions() {
            // Act
            var playable = catalog.playableQuests();

            // Assert
            assertThat(playable)
                    .containsOnlyKeys(
                            QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID,
                            QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID,
                            QuestDefinitionFixtures.DISCOVER_ANCIENT_CITY_QUEST_ID,
                            QuestDefinitionFixtures.DELIVER_BARRICADE_SUPPLIES_QUEST_ID
                    );
        }
    }

    @Nested
    class GetQuest {

        @Test
        void exposesTheDeliveryMetadataOfTheYamlDefinition() {
            // Act
            var quest = catalog.getQuest(QuestDefinitionFixtures.DELIVER_BARRICADE_SUPPLIES_QUEST_ID);

            // Assert
            assertThat(quest)
                    .get()
                    .extracting(Quest::objectives)
                    .asInstanceOf(list(Objective.class))
                    .filteredOn(objective -> DELIVERY_OBJECTIVE_KEY.equals(objective.getKey()))
                    .singleElement()
                    .isInstanceOf(DeliveryObjective.class)
                    .satisfies(objective -> {
                        DeliveryObjective delivery = (DeliveryObjective) objective;
                        assertThat(delivery.npcId()).isEqualTo(DELIVERY_NPC_ID);
                        assertThat(delivery.item()).isEqualTo(DELIVERY_ITEM);
                        assertThat(delivery.amount()).isEqualTo(12);
                    });
        }
    }
}
