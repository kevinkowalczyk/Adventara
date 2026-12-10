package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.list;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.testconfig.DaoIntegrationQuestTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Verifies the quest catalogue with actual quest definitions. The fixture quests model a
 * small village story and include a retired definition to cover the split
 * between playable and deprecated quest views.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        TestConfig.class,
        DaoIntegrationQuestTestConfig.class
})
class QuestCatalogIntegrationTest {

    private static final ObjectiveKey DELIVERY_OBJECTIVE_KEY = ObjectiveKey.of("barricade_supplies");
    private static final NpcId DELIVERY_NPC_ID = NpcId.of("miner");
    private static final String DELIVERY_ITEM = "oak_log";

    @Autowired
    private QuestCatalogQuery catalog;

    @Test
    void getQuests_ShouldExposeAllValidatedYamlDefinitions() {
        // Assert
        assertThat(catalog.allQuests())
                .containsOnlyKeys(
                        DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID,
                        DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DISCOVER_ANCIENT_CITY_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID
                )
                .extractingByKey(DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID)
                .extracting(Quest::name)
                .isEqualTo("Defend the Village Watch");
    }

    @Test
    void playableQuests_ShouldExcludeDeprecatedYamlDefinitions() {
        // Assert
        assertThat(catalog.playableQuests())
                .containsOnlyKeys(
                        DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DISCOVER_ANCIENT_CITY_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID
                );
    }

    @Test
    void getQuest_ShouldExposeDeliveryMetadataFromYamlDefinitions() {
        assertThat(catalog.getQuest(DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID))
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
