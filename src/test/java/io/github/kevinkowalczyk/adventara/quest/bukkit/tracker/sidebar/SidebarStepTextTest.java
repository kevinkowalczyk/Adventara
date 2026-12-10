package io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.sidebar;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceContact;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SidebarStepTextTest {

    private static final CampaignGuidanceContact ELIN = new CampaignGuidanceContact(NpcId.of("farmer"), "Farmer Elin");

    @Test
    void of_ShouldOmitStepsTheQuestListAlreadyShows() {
        assertThat(SidebarStepText.of(step(CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty()))).isEmpty();
    }

    @Test
    void of_ShouldNameTheQuestForJournalActions() {
        assertThat(SidebarStepText.of(step(CampaignGuidanceAction.CLAIM_REWARD, Optional.empty())))
                .contains("Claim: Defend Ashwood");
        assertThat(SidebarStepText.of(step(CampaignGuidanceAction.ACCEPT_FROM_JOURNAL, Optional.empty())))
                .contains("New quest: Defend Ashwood");
    }

    @ParameterizedTest
    @EnumSource(value = CampaignGuidanceAction.class, names = {"UNLOCK_AT_NPC", "ACCEPT_AT_NPC", "ACCEPT_IN_DIALOGUE"})
    void of_ShouldNameTheNpcForNpcActions(CampaignGuidanceAction action) {
        assertThat(SidebarStepText.of(step(action, Optional.of(ELIN)))).contains("Talk to Farmer Elin");
    }

    @Test
    void of_ShouldShortenLongQuestNames() {
        CampaignGuidanceStep step = new CampaignGuidanceStep(QuestId.of("long"), "The Extremely Long Quest Name of Ashwood",
                CampaignGuidanceAction.CLAIM_REWARD, Optional.empty(), List.of());

        assertThat(SidebarStepText.of(step)).contains("Claim: The Extremely Long…");
    }

    private static CampaignGuidanceStep step(CampaignGuidanceAction action, Optional<CampaignGuidanceContact> contact) {
        return new CampaignGuidanceStep(QuestId.of("defend"), "Defend Ashwood", action, contact, List.of());
    }
}
