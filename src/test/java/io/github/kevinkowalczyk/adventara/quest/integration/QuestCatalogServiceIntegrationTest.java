package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.NpcQuestDirectory;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.testconfig.DaoIntegrationQuestTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class, DaoIntegrationQuestTestConfig.class})
class QuestCatalogServiceIntegrationTest {

    private static final QuestId GATHER_TIMBER_QUEST_ID =
            DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID;

    private static final QuestId DEFEND_WATCH_QUEST_ID =
            DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID;

    private static final QuestId RETIRED_ERRAND_QUEST_ID =
            DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID;

    private static final QuestId DELIVERY_QUEST_ID =
            DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID;

    private static final NpcId MINER_NPC_ID = NpcId.of("miner");
    private static final NpcId FARMER_NPC_ID = NpcId.of("farmer");
    private static final QuestId UNKNOWN_QUEST_ID = QuestId.of("unknown_quest");
    private static final NpcId UNKNOWN_NPC_ID = NpcId.of("unknown_npc");

    @Autowired
    private QuestCatalogQuery catalog;

    @Autowired
    private NpcQuestDirectory npcQuests;

    @Test
    void getQuest_ShouldResolveKnownQuestIncludingDeprecatedAndRejectUnknownQuest() {
        assertThat(catalog.getQuest(QuestId.of(DEFEND_WATCH_QUEST_ID.value())))
                .get()
                .extracting(Quest::name)
                .isEqualTo("Defend the Village Watch");
        assertThat(catalog.getQuest(QuestId.of(RETIRED_ERRAND_QUEST_ID.value()))).isPresent();

        assertThat(catalog.getQuest(UNKNOWN_QUEST_ID)).isEmpty();
    }

    @Test
    void getQuest_ShouldExposeRequirementsFromYamlDefinitions() {
        assertThat(catalog.getQuest(QuestId.of(DEFEND_WATCH_QUEST_ID.value())).orElseThrow().requirements())
                .extracting(Object::getClass)
                .containsExactly(CompletedQuestRequirement.class, TalkToNpcRequirement.class);
    }

    @Test
    void offersFor_ShouldReturnQuestsForNpcAndRejectUnknownNpc() {
        assertThat(npcQuests.offersFor(MINER_NPC_ID))
                .extracting(Quest::id)
                .containsExactly(GATHER_TIMBER_QUEST_ID);

        assertThat(npcQuests.offersFor(FARMER_NPC_ID))
                .extracting(Quest::id)
                .containsExactly(DEFEND_WATCH_QUEST_ID);

        assertThat(npcQuests.offersFor(UNKNOWN_NPC_ID)).isEmpty();
        assertThat(npcQuests.offersFor(null)).isEmpty();
    }

    @Test
    void deliveriesFor_ShouldReturnQuestsWithDeliveryObjectivesForNpc() {
        assertThat(npcQuests.deliveriesFor(MINER_NPC_ID))
                .extracting(Quest::id)
                .containsExactly(DELIVERY_QUEST_ID);

        assertThat(npcQuests.deliveriesFor(FARMER_NPC_ID)).isEmpty();
        assertThat(npcQuests.deliveriesFor(UNKNOWN_NPC_ID)).isEmpty();
        assertThat(npcQuests.deliveriesFor(null)).isEmpty();
    }
}
