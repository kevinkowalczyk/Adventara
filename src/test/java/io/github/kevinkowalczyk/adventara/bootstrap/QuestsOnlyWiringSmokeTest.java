package io.github.kevinkowalczyk.adventara.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementDefinitionSource;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardItemCatalogQuery;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

/**
 * Repeats the wiring smoke test on a data folder that holds nothing but one quest: no NPCs, rewards,
 * campaigns, dialogues, encounters or achievements.
 */
@TestPropertySource(properties = "adventara.test.data-folder=src/test/resources/quests-only")
class QuestsOnlyWiringSmokeTest extends ApplicationWiringSmokeTest {

    @Autowired
    private QuestCatalogQuery quests;

    @Autowired
    private NpcCatalogQuery npcs;

    @Autowired
    private RewardItemCatalogQuery rewards;

    @Autowired
    private CampaignRepository campaigns;

    @Autowired
    private EncounterCatalogQuery encounters;

    @Autowired
    private AchievementDefinitionSource achievements;

    @Test
    void loadsTheQuestAndLeavesTheOtherCataloguesEmpty() {
        // Assert
        assertThat(quests.allQuests()).containsOnlyKeys(QuestId.of("first_steps"));
        assertThat(npcs.all()).isEmpty();
        assertThat(rewards.ids()).isEmpty();
        assertThat(campaigns.findAll()).isEmpty();
        assertThat(encounters.encounterIds()).isEmpty();
        assertThat(achievements.getIds()).isEmpty();
    }
}
