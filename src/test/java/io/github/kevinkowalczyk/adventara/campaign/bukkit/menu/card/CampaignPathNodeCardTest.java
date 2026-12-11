package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPathNode;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import org.junit.jupiter.api.Test;

class CampaignPathNodeCardTest {

    @Test
    void hidesLockedQuestDetails() {
        // Arrange
        CampaignPathNode node = new CampaignPathNode(QuestId.of("secret_final_quest"), "The Hidden Finale", QuestStatus.LOCKED);

        // Act
        CampaignPathNodeCard card = CampaignPathNodeCard.from(node, true);

        // Assert
        assertThat(card.questId()).isEmpty();
        assertThat(card.title()).isEqualTo("???");
        assertThat(card.iconKey()).isEqualTo("minecraft:gray_stained_glass_pane");
        assertThat(card.spoilerHidden()).isTrue();
        assertThat(card.glint()).isFalse();
    }

    @Test
    void mapsCompletedCurrentAndUpcomingNodes() {
        // Arrange
        CampaignPathNode completed = new CampaignPathNode(QuestId.of("done"), "Completed Quest", QuestStatus.COMPLETED);
        CampaignPathNode current = new CampaignPathNode(QuestId.of("active"), "Current Quest", QuestStatus.ACTIVE);
        CampaignPathNode upcoming = new CampaignPathNode(QuestId.of("next"), "Next Quest", QuestStatus.UNLOCKED);

        // Act
        CampaignPathNodeCard completedCard = CampaignPathNodeCard.from(completed, false);
        CampaignPathNodeCard currentCard = CampaignPathNodeCard.from(current, true);
        CampaignPathNodeCard upcomingCard = CampaignPathNodeCard.from(upcoming, false);

        // Assert
        assertThat(completedCard)
                .extracting(CampaignPathNodeCard::iconKey, CampaignPathNodeCard::symbol)
                .containsExactly("minecraft:emerald", "✔");
        assertThat(currentCard)
                .extracting(CampaignPathNodeCard::iconKey, CampaignPathNodeCard::symbol,
                        CampaignPathNodeCard::glint)
                .containsExactly("minecraft:compass", "★", true);
        assertThat(upcomingCard)
                .extracting(CampaignPathNodeCard::iconKey, CampaignPathNodeCard::symbol)
                .containsExactly("minecraft:writable_book", "✦");
    }
}
