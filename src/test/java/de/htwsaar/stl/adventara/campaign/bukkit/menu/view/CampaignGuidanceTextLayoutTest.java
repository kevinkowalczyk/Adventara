package de.htwsaar.stl.adventara.campaign.bukkit.menu.view;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bukkit.gui.Page;
import de.htwsaar.stl.adventara.bukkit.gui.Pagination;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CampaignGuidanceTextLayoutTest {

    @Test
    void wrap_ShouldKeepLongNamesAndEveryStepReachableAcrossPages() {
        // Arrange
        String longNpcName = "FarmerElinOfTheNorthernTimberBarricadeDistrict";
        String longQuestName = "TimberForTheBarricadesBeyondTheNorthernWatchtower";
        String firstStep = "Talk to \"" + longNpcName + "\" to accept \"" + longQuestName + "\".";
        String secondStep = "Accept \"Supplies For The Watch\" in your Quest Journal.";
        CampaignGuidancePresentation presentation = new CampaignGuidancePresentation(
                "Next steps",
                "Next steps for your tracked campaign.",
                Optional.of(firstStep),
                List.of(firstStep, secondStep)
        );
        CampaignGuidanceTextLayout layout = new CampaignGuidanceTextLayout();

        // Act
        List<String> lines = layout.wrap(presentation, 18);
        List<String> pagedLines = readAllPages(lines, 4);

        // Assert
        assertThat(pagedLines).containsExactlyElementsOf(lines);
        assertThat(lines.getFirst()).startsWith("★ ");
        String allLines = String.join("", lines);
        assertThat(allLines).contains(longNpcName, longQuestName, "Supplies", "Watch");
        assertThat(lines).allSatisfy(line -> assertThat(line.length()).isLessThanOrEqualTo(18));
    }

    @Test
    void wrap_ShouldShowStateMessageWhenThereAreNoSteps() {
        // Arrange
        CampaignGuidancePresentation presentation = new CampaignGuidancePresentation(
                "Next steps",
                "No next steps are available for your tracked campaign right now.",
                Optional.empty(),
                List.of()
        );

        // Act
        List<String> lines = new CampaignGuidanceTextLayout().wrap(presentation, 16);

        // Assert
        assertThat(String.join("", lines))
                .contains("No", "next", "steps", "tracked", "campaign", "right", "now.");
        assertThat(lines).allSatisfy(line -> assertThat(line.length()).isLessThanOrEqualTo(16));
    }

    /** Uses the menu's production pagination helper to prove no wrapped line is unreachable. */
    private List<String> readAllPages(List<String> lines, int pageSize) {
        Pagination<String> pagination = new Pagination<>();
        List<String> results = new ArrayList<>();
        int pageNumber = 0;
        Page<String> page;
        do {
            page = pagination.page(lines, pageNumber++, pageSize);
            results.addAll(page.entries());
        } while (page.hasNextPage());
        return List.copyOf(results);
    }
}
