package de.htwsaar.stl.questplugin.quests.database.integration;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.quest.database.QuestsDao;
import de.htwsaar.stl.questplugin.quest.definition.loader.QuestLoader;
import de.htwsaar.stl.questplugin.quest.definition.registry.QuestRegistry;
import de.htwsaar.stl.questplugin.quest.definition.registry.QuestRegistryImpl;
import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidator;
import de.htwsaar.stl.questplugin.quest.definition.validator.cyclic.CyclicDependencyValidator;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the DAO with actual quest definitions. The fixture quests model a
 * small village story and include a retired definition to cover the split
 * between playable and deprecated quest views.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        TestConfig.class,
        QuestsDaoIntegrationTest.FixtureConfig.class
})
class QuestsDaoIntegrationTest {

    private static final String GATHER_TIMBER_QUEST_ID = "gather_timber_for_the_watch";
    private static final String DEFEND_WATCH_QUEST_ID = "defend_the_village_watch";
    private static final String RETIRED_ERRAND_QUEST_ID = "retired_millers_errand";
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
                        GATHER_TIMBER_QUEST_ID,
                        DEFEND_WATCH_QUEST_ID,
                        RETIRED_ERRAND_QUEST_ID
                )
                .extractingByKey(DEFEND_WATCH_QUEST_ID)
                .extracting(Quest::getName)
                .isEqualTo("Defend the Village Watch");
    }

    @Test
    void playableQuests_ShouldExcludeDeprecatedYamlDefinitions() {
        // Assert
        assertThat(questsDao.playableQuests())
                .containsOnlyKeys(GATHER_TIMBER_QUEST_ID, DEFEND_WATCH_QUEST_ID);
    }

    @Test
    void deprecatedQuests_ShouldContainRetiredYamlDefinitionsOnly() {
        // Assert
        assertThat(questsDao.deprecatedQuests())
                .containsOnlyKeys(RETIRED_ERRAND_QUEST_ID)
                .extractingByKey(RETIRED_ERRAND_QUEST_ID)
                .extracting(Quest::getName)
                .isEqualTo("The Retired Miller's Errand");
    }

    @Test
    void getQuestsForNpc_ShouldUseRequirementsFromYamlDefinitions() {
        // Assert
        assertThat(questsDao.getQuestsForNpc(MINER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(GATHER_TIMBER_QUEST_ID);

        assertThat(questsDao.getQuestsForNpc(FARMER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(DEFEND_WATCH_QUEST_ID);

        assertThat(questsDao.getQuestsForNpc(UNKNOWN_NPC_ID)).isEmpty();
    }

    @Configuration
    static class FixtureConfig {

        @Bean
        @Primary
        QuestRegistry fixtureQuestRegistry(
                NpcRepository npcRepository,
                QuestLoader questLoader,
                QuestValidator questValidator,
                CyclicDependencyValidator cyclicDependencyValidator
        ) {
            return new QuestRegistryImpl(
                    npcRepository,
                    questLoader,
                    questValidator,
                    List.of(
                            "dao-integration/gather_timber_for_the_watch.yml",
                            "dao-integration/defend_the_village_watch.yml",
                            "dao-integration/retired_millers_errand.yml"
                    ),
                    cyclicDependencyValidator
            );
        }

    }

}
