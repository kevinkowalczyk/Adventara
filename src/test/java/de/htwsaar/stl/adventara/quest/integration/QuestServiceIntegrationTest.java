package de.htwsaar.stl.adventara.quest.integration;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import de.htwsaar.stl.adventara.TestConfig;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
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
class QuestServiceIntegrationTest {

    private static final String GATHER_TIMBER_QUEST_ID =
            DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID;

    private static final String DEFEND_WATCH_QUEST_ID =
            DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID;

    private static final String RETIRED_ERRAND_QUEST_ID =
            DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID;

    public static final String ANCIENT_CITY_QUEST_ID =
            DaoIntegrationQuestTestConfig.DISCOVER_ANCIENT_CITY_QUEST_ID;

    private static final String DELIVERY_QUEST_ID =
            DaoIntegrationQuestTestConfig.DELIVER_BARRICADE_SUPPLIES_QUEST_ID;

    private static final String MINER_NPC_ID = "miner";
    private static final String FARMER_NPC_ID = "farmer";
    private static final String UNKNOWN_QUEST_ID = "unknown_quest";
    private static final String UNKNOWN_NPC_ID = "unknown_npc";

    @Autowired
    private QuestService questService;

    @Test
    void getAllQuests_ShouldIncludePlayableAndDeprecatedQuests() {
        assertThat(questService.getAllQuests())
                .containsOnlyKeys(
                        GATHER_TIMBER_QUEST_ID,
                        DEFEND_WATCH_QUEST_ID,
                        RETIRED_ERRAND_QUEST_ID,
                        ANCIENT_CITY_QUEST_ID,
                        DELIVERY_QUEST_ID
                );
    }

    @Test
    void getPlayableQuests_ShouldReturnNonDeprecatedQuests() {
        assertThat(questService.getPlayableQuests())
                .containsOnlyKeys(
                        GATHER_TIMBER_QUEST_ID,
                        DEFEND_WATCH_QUEST_ID,
                        ANCIENT_CITY_QUEST_ID,
                        DELIVERY_QUEST_ID
                );
    }

    @Test
    void getDeprecatedQuests_ShouldReturnRetiredQuestsOnly() {
        assertThat(questService.getDeprecatedQuests())
                .containsOnlyKeys(RETIRED_ERRAND_QUEST_ID)
                .extractingByKey(RETIRED_ERRAND_QUEST_ID)
                .extracting(Quest::isDeprecated)
                .isEqualTo(true);
    }

    @Test
    void getQuest_ShouldResolveKnownQuestAndReturnNullForUnknownQuest() {
        assertThat(questService.getQuest(DEFEND_WATCH_QUEST_ID))
                .extracting(Quest::getName)
                .isEqualTo("Defend the Village Watch");

        assertThat(questService.getQuest(UNKNOWN_QUEST_ID)).isNull();
    }

    @Test
    void getRequirements_ShouldExposeRequirementsAndReturnEmptyForUnknownQuest() {
        assertThat(questService.getRequirements(DEFEND_WATCH_QUEST_ID))
                .extracting(Object::getClass)
                .containsExactly(CompletedQuestRequirement.class, TalkToNpcRequirement.class);

        assertThat(questService.getRequirements(UNKNOWN_QUEST_ID)).isEmpty();
    }

    @Test
    void getEligibleOffers_ShouldReturnQuestsForNpcAndRejectUnknownNpc() {
        assertThat(questService.getEligibleOffers(MINER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(GATHER_TIMBER_QUEST_ID);

        assertThat(questService.getEligibleOffers(FARMER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(DEFEND_WATCH_QUEST_ID);

        assertThat(questService.getEligibleOffers(UNKNOWN_NPC_ID)).isEmpty();
        assertThat(questService.getEligibleOffers(null)).isEmpty();
    }

    @Test
    void getDeliveryQuests_ShouldReturnQuestsWithDeliveryObjectivesForNpc() {
        assertThat(questService.getDeliveryQuests(MINER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(DELIVERY_QUEST_ID);

        assertThat(questService.getDeliveryQuests(FARMER_NPC_ID)).isEmpty();
        assertThat(questService.getDeliveryQuests(UNKNOWN_NPC_ID)).isEmpty();
        assertThat(questService.getDeliveryQuests(null)).isEmpty();
    }

}
