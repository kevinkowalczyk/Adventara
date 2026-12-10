package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPathNode;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import org.junit.jupiter.api.Test;

class CampaignPathNodeCardTest {

    @Test
    void from_ShouldHideLockedQuestDetails() {
        CampaignPathNodeCard card = CampaignPathNodeCard.from(
                new CampaignPathNode(QuestId.of("secret_final_quest"), "The Hidden Finale", QuestStatus.LOCKED), true);

        assertThat(card.questId()).isEmpty();
        assertThat(card.title()).isEqualTo("???");
        assertThat(card.iconKey()).isEqualTo("minecraft:gray_stained_glass_pane");
        assertThat(card.spoilerHidden()).isTrue();
        assertThat(card.glint()).isFalse();
    }

    @Test
    void from_ShouldMapCompletedCurrentAndUpcomingNodes() {
        CampaignPathNode completed = new CampaignPathNode(QuestId.of("done"), "Completed Quest", QuestStatus.COMPLETED);
        CampaignPathNode current = new CampaignPathNode(QuestId.of("active"), "Current Quest", QuestStatus.ACTIVE);
        CampaignPathNode upcoming = new CampaignPathNode(QuestId.of("next"), "Next Quest", QuestStatus.UNLOCKED);

        assertThat(CampaignPathNodeCard.from(completed, false))
                .extracting(CampaignPathNodeCard::iconKey, CampaignPathNodeCard::symbol)
                .containsExactly("minecraft:emerald", "✔");
        assertThat(CampaignPathNodeCard.from(current, true))
                .extracting(CampaignPathNodeCard::iconKey, CampaignPathNodeCard::symbol,
                        CampaignPathNodeCard::glint)
                .containsExactly("minecraft:compass", "★", true);
        assertThat(CampaignPathNodeCard.from(upcoming, false))
                .extracting(CampaignPathNodeCard::iconKey, CampaignPathNodeCard::symbol)
                .containsExactly("minecraft:writable_book", "✦");
    }
}
