package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignOverviewEntry;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CampaignCardModelTest {

    @Test
    void from_ShouldUseStatusIconsCountsRequirementsAndTrackedGuidance() {
        CampaignCardModel model = CampaignCardModel.from(new CampaignOverviewEntry(
                CampaignId.of("forest"), "Forest Story", CampaignStatus.IN_PROGRESS, true, "A short story.",
                1, 3, Optional.of("Talk to Farmer Elin."), List.of("Prologue")));

        assertThat(model.iconKey()).isEqualTo("minecraft:compass");
        assertThat(model.completedQuestCount()).isEqualTo(1);
        assertThat(model.totalQuestCount()).isEqualTo(3);
        assertThat(model.progressLabel()).contains("▰", "1 / 3 quests");
        assertThat(model.nextLabel()).contains("Next: Talk to Farmer Elin.");
        assertThat(model.requirementLines()).containsExactly("✖ Complete \"Prologue\"");
        assertThat(model.tracked()).isTrue();
    }

    @Test
    void from_ShouldHideNextStepForUntrackedStoriesAndMapAllStatuses() {
        for (CampaignStatus status : CampaignStatus.values()) {
            CampaignCardModel model = CampaignCardModel.from(new CampaignOverviewEntry(
                    CampaignId.of("story"), "Story", status, false, "", 0, 0,
                    Optional.of("secret guidance"), List.of()));

            assertThat(model.iconKey()).isEqualTo(CampaignCardModel.iconKeyFor(status));
            assertThat(model.nextLabel()).isEmpty();
            assertThat(model.progressLabel()).contains("0 / 0 quests");
        }
    }

    @Test
    void from_ShouldWrapTeaserToTwoLinesAndMarkTruncation() {
        String description = "A winding story through the old forest and the village beyond "
                + "where the people await their brave protector.";

        List<String> teaser = CampaignCardModel.from(new CampaignOverviewEntry(
                CampaignId.of("story"), "Story", CampaignStatus.AVAILABLE, false, description,
                0, 2, Optional.empty(), List.of())).teaserLines();

        assertThat(teaser).hasSize(2);
        assertThat(teaser).allSatisfy(line -> assertThat(line.length()).isLessThanOrEqualTo(32));
        assertThat(teaser.getLast()).endsWith("…");
    }

    @Test
    void from_ShouldBreakAndEllipsizeAnOverlongWord() {
        List<String> teaser = CampaignCardModel.from(new CampaignOverviewEntry(
                CampaignId.of("story"), "Story", CampaignStatus.AVAILABLE, false, "x".repeat(100),
                0, 1, Optional.empty(), List.of())).teaserLines();

        assertThat(teaser).singleElement().satisfies(line -> {
            assertThat(line).hasSize(32);
            assertThat(line).endsWith("…");
        });
    }
}
