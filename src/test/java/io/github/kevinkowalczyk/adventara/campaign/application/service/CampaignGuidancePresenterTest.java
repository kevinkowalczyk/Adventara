package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceContact;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceObjective;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CampaignGuidancePresenterTest {

    @Test
    void present_ShouldFormatAllActionsAndPreserveConfiguredNames() {
        // Arrange
        CampaignGuidanceContact elin = new CampaignGuidanceContact(NpcId.of("farmer_elin"), "Farmer Elin");
        CampaignGuidance guidance = new CampaignGuidance(
                4,
                CampaignGuidanceState.AVAILABLE,
                Optional.of(CampaignId.of("ashwood")),
                List.of(
                        new CampaignGuidanceStep(
                                QuestId.of("ready_quest"), "The Last Timber",
                                CampaignGuidanceAction.CLAIM_REWARD,
                                Optional.empty(), List.of()
                        ),
                        new CampaignGuidanceStep(
                                QuestId.of("active_quest"), "Guard the Northern Road",
                                CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty(),
                                List.of(new CampaignGuidanceObjective(ObjectiveKey.of("logs"), "Deliver logs", 2, 5))
                        ),
                        new CampaignGuidanceStep(
                                QuestId.of("journal_quest"), "Supplies for the Watch",
                                CampaignGuidanceAction.ACCEPT_FROM_JOURNAL,
                                Optional.empty(), List.of()
                        ),
                        new CampaignGuidanceStep(
                                QuestId.of("unlock_quest"), "Repair the Barricade",
                                CampaignGuidanceAction.UNLOCK_AT_NPC, Optional.of(elin), List.of()
                        ),
                        new CampaignGuidanceStep(
                                QuestId.of("menu_quest"), "Meet the Watch",
                                CampaignGuidanceAction.ACCEPT_AT_NPC,
                                Optional.of(elin), List.of()
                        ),
                        new CampaignGuidanceStep(
                                QuestId.of("dialogue_quest"), "A Word with the Farmer",
                                CampaignGuidanceAction.ACCEPT_IN_DIALOGUE,
                                Optional.of(elin), List.of()
                        )
                )
        );

        // Act
        var presentation = new CampaignGuidancePresenter().present(guidance);

        // Assert
        assertThat(presentation.heading()).isEqualTo("Next steps");
        assertThat(presentation.statusText()).isEqualTo("Next steps for your tracked campaign.");
        assertThat(presentation.highlightedStep())
                .isEqualTo(presentation.orderedSteps().stream().findFirst());
        assertThat(presentation.orderedSteps()).containsExactly(
                "Left click to complete \"The Last Timber\" in your Quest Journal and claim its"
                        + " rewards.",
                "Continue \"Guard the Northern Road\":\nDeliver logs (2/5)",
                "Accept \"Supplies for the Watch\" in your Quest Journal.",
                "Talk to \"Farmer Elin\" to accept \"Repair the Barricade\".",
                "Talk to \"Farmer Elin\" to accept \"Meet the Watch\".",
                "Talk to \"Farmer Elin\" and accept \"A Word with the Farmer\" in dialogue."
        );
    }

    @Test
    void present_ShouldDescribeNonAvailableStatesAsTrackedCampaignGuidance() {
        // Arrange
        List<CampaignGuidanceState> states = List.of(
                CampaignGuidanceState.LOADING,
                CampaignGuidanceState.FAILED,
                CampaignGuidanceState.UNAVAILABLE,
                CampaignGuidanceState.NO_TRACKED_CAMPAIGN,
                CampaignGuidanceState.NO_STEPS
        );

        // Act
        List<String> messages = states.stream()
                .map(state -> new CampaignGuidance(0, state, Optional.empty(), List.of()))
                .map(new CampaignGuidancePresenter()::present)
                .map(presentation -> presentation.statusText())
                .toList();

        // Assert
        assertThat(messages).containsExactly(
                "Loading guidance for your tracked campaign.",
                "Could not load guidance for your tracked campaign.",
                "Tracked campaign guidance is unavailable.",
                "Track an in-progress campaign to get next steps.",
                "No next steps are available for your tracked campaign right now."
        );
    }
}
