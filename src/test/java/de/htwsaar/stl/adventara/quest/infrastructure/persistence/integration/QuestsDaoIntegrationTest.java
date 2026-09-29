package de.htwsaar.stl.adventara.quest.infrastructure.persistence.integration;

import de.htwsaar.stl.adventara.TestConfig;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestsDao;
import de.htwsaar.stl.testconfig.DaoIntegrationQuestTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the DAO with actual quest definitions. The fixture quests model a
 * small village story and include a retired definition to cover the split
 * between playable and deprecated quest views.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        TestConfig.class,
        DaoIntegrationQuestTestConfig.class
})
class QuestsDaoIntegrationTest {

    private static final String DELIVERY_OBJECTIVE_KEY = "barricade_supplies";
    private static final String DELIVERY_NPC_ID = "miner";
    private static final String DELIVERY_ITEM = "oak_log";

    @Autowired
    private QuestsDao questsDao;

    @Test
    void getQuests_ShouldExposeAllValidatedYamlDefinitions() {
        // Assert
        assertThat(questsDao.getQuests())
                .containsOnlyKeys(
                        DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID,
                        DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DISCOVER_ANCIENT_CITY_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID
                )
                .extractingByKey(DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID)
                .extracting(Quest::getName)
                .isEqualTo("Defend the Village Watch");
    }

    @Test
    void playableQuests_ShouldExcludeDeprecatedYamlDefinitions() {
        // Assert
        assertThat(questsDao.playableQuests())
                .containsOnlyKeys(
                        DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DISCOVER_ANCIENT_CITY_QUEST_ID,
                        DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID
                );
    }

    @Test
    void deprecatedQuests_ShouldContainRetiredYamlDefinitionsOnly() {
        // Assert
        assertThat(questsDao.deprecatedQuests())
                .containsOnlyKeys(DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID)
                .extractingByKey(DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID)
                .extracting(Quest::getName)
                .isEqualTo("The Retired Miller's Errand");
    }

    @Test
    void getObjectives_ShouldExposeDeliveryMetadataFromYamlDefinitions() {
        assertThat(questsDao.getObjectives(DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID))
                .filteredOn(objective -> DELIVERY_OBJECTIVE_KEY.equals(objective.getKey()))
                .singleElement()
                .isInstanceOf(DeliveryObjective.class)
                .satisfies(objective -> {
                    DeliveryObjective delivery = (DeliveryObjective) objective;
                    assertThat(delivery.npc()).isEqualTo(DELIVERY_NPC_ID);
                    assertThat(delivery.item()).isEqualTo(DELIVERY_ITEM);
                    assertThat(delivery.amount()).isEqualTo(12);
                });
    }

}
