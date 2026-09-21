package de.htwsaar.stl.questplugin.quests.database.integration;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.quest.database.QuestsDao;
import de.htwsaar.stl.questplugin.quest.model.Quest;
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

    private static final String MINER_NPC_ID = "miner";
    private static final String FARMER_NPC_ID = "farmer";
    private static final String UNKNOWN_NPC_ID = "unknown_npc";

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
                        DaoIntegrationQuestTestConfig.DISCOVER_ANCIENT_CITY_QUEST_ID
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
                        DaoIntegrationQuestTestConfig.DISCOVER_ANCIENT_CITY_QUEST_ID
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
    void getQuestsForNpc_ShouldUseRequirementsFromYamlDefinitions() {
        // Assert
        assertThat(questsDao.getQuestsForNpc(MINER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID);

        assertThat(questsDao.getQuestsForNpc(FARMER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID);

        assertThat(questsDao.getQuestsForNpc(UNKNOWN_NPC_ID)).isEmpty();
    }

}
