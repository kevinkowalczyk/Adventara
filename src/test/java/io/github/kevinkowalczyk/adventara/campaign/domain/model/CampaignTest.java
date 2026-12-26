package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CampaignTest {

    private static final CampaignId ID = CampaignId.of("story");

    @Test
    void doesNotChangeWithTheListsItWasBuiltFrom() {
        // Arrange
        List<QuestId> quests = new ArrayList<>(List.of(QuestId.of("first")));
        Campaign campaign = Campaign.builder().id(ID).quests(quests).build();

        // Act
        quests.clear();

        // Assert
        assertThat(campaign.quests()).containsExactly(QuestId.of("first"));
    }

    @Test
    void usesTheIdWhenTheNameIsBlank() {
        // Act & Assert
        assertThat(Campaign.builder().id(ID).name(" ").build().name()).isEqualTo("story");
    }

    @Test
    void rejectsIncompleteParts() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> Campaign.builder().build());
        assertThatNullPointerException().isThrownBy(() -> new Completion(null));
        assertThatNullPointerException().isThrownBy(() -> new CampaignRequirement(null, ID));
        assertThatNullPointerException()
                .isThrownBy(() -> new CampaignRequirement(CampaignType.CAMPAIGN_COMPLETED, null));
    }
}
