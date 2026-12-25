package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceContact;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SidebarStepTextTest {

    private static final CampaignGuidanceContact ELIN = new CampaignGuidanceContact(NpcId.of("farmer"), "Farmer Elin");

    @Nested
    class Of {

        @Test
        void omitsStepsTheQuestListAlreadyShows() {
            // Act
            Optional<String> text = SidebarStepText.of(step(CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty()));

            // Assert
            assertThat(text).isEmpty();
        }

        @Test
        void namesTheQuestForJournalActions() {
            // Act
            Optional<String> claim = SidebarStepText.of(step(CampaignGuidanceAction.CLAIM_REWARD, Optional.empty()));
            Optional<String> accept = SidebarStepText.of(step(CampaignGuidanceAction.ACCEPT_FROM_JOURNAL, Optional.empty()));

            // Assert
            assertThat(claim).contains("Claim: Defend Ashwood");
            assertThat(accept).contains("New quest: Defend Ashwood");
        }

        @ParameterizedTest
        @EnumSource(value = CampaignGuidanceAction.class, names = {"UNLOCK_AT_NPC", "ACCEPT_AT_NPC", "ACCEPT_IN_DIALOGUE"})
        void namesTheNpcForNpcActions(CampaignGuidanceAction action) {
            // Act
            Optional<String> text = SidebarStepText.of(step(action, Optional.of(ELIN)));

            // Assert
            assertThat(text).contains("Talk to Farmer Elin");
        }

        @Test
        void shortensLongQuestNames() {
            // Arrange
            CampaignGuidanceStep step = new CampaignGuidanceStep(QuestId.of("long"), "The Extremely Long Quest Name of Ashwood",
                    CampaignGuidanceAction.CLAIM_REWARD, Optional.empty(), List.of());

            // Act
            Optional<String> text = SidebarStepText.of(step);

            // Assert
            assertThat(text).contains("Claim: The Extremely Long…");
        }
    }

    private static CampaignGuidanceStep step(CampaignGuidanceAction action, Optional<CampaignGuidanceContact> contact) {
        return new CampaignGuidanceStep(QuestId.of("defend"), "Defend Ashwood", action, contact, List.of());
    }
}
