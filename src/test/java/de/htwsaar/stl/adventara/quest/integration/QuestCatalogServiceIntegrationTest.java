package de.htwsaar.stl.adventara.quest.integration;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.TestConfig;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestDirectory;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.testconfig.DaoIntegrationQuestTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class, DaoIntegrationQuestTestConfig.class})
class QuestCatalogServiceIntegrationTest {

    private static final String GATHER_TIMBER_QUEST_ID =
            DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID;

    private static final String DEFEND_WATCH_QUEST_ID =
            DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID;

    private static final String RETIRED_ERRAND_QUEST_ID =
            DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID;

    private static final String DELIVERY_QUEST_ID =
            DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID;

    private static final String MINER_NPC_ID = "miner";
    private static final String FARMER_NPC_ID = "farmer";
    private static final String UNKNOWN_QUEST_ID = "unknown_quest";
    private static final String UNKNOWN_NPC_ID = "unknown_npc";

    @Autowired
    private QuestCatalogQuery catalog;

    @Autowired
    private NpcQuestDirectory npcQuests;

    @Test
    void getQuest_ShouldResolveKnownQuestIncludingDeprecatedAndRejectUnknownQuest() {
        assertThat(catalog.getQuest(DEFEND_WATCH_QUEST_ID))
                .get()
                .extracting(Quest::getName)
                .isEqualTo("Defend the Village Watch");
        assertThat(catalog.getQuest(RETIRED_ERRAND_QUEST_ID)).isPresent();

        assertThat(catalog.getQuest(UNKNOWN_QUEST_ID)).isEmpty();
    }

    @Test
    void getQuest_ShouldExposeRequirementsFromYamlDefinitions() {
        assertThat(catalog.getQuest(DEFEND_WATCH_QUEST_ID).orElseThrow().getRequirements())
                .extracting(Object::getClass)
                .containsExactly(CompletedQuestRequirement.class, TalkToNpcRequirement.class);
    }

    @Test
    void offersFor_ShouldReturnQuestsForNpcAndRejectUnknownNpc() {
        assertThat(npcQuests.offersFor(MINER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(GATHER_TIMBER_QUEST_ID);

        assertThat(npcQuests.offersFor(FARMER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(DEFEND_WATCH_QUEST_ID);

        assertThat(npcQuests.offersFor(UNKNOWN_NPC_ID)).isEmpty();
        assertThat(npcQuests.offersFor(null)).isEmpty();
    }

    @Test
    void deliveriesFor_ShouldReturnQuestsWithDeliveryObjectivesForNpc() {
        assertThat(npcQuests.deliveriesFor(MINER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(DELIVERY_QUEST_ID);

        assertThat(npcQuests.deliveriesFor(FARMER_NPC_ID)).isEmpty();
        assertThat(npcQuests.deliveriesFor(UNKNOWN_NPC_ID)).isEmpty();
        assertThat(npcQuests.deliveriesFor(null)).isEmpty();
    }
}
