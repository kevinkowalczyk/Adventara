package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebar;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Everything on the sidebar except the route line. Computing it reads the campaign path and
 * guidance, so it is cached while only the wayfinder's distance or arrow changes.
 *
 * @param guidanceEnabled whether the story header and story block are shown at all
 * @param campaignName tracked story, shown as title
 * @param nextStep short next action of the tracked story
 * @param storyQuests active and ready quests of the tracked story
 * @param pinnedQuests manual pins not already shown by the story block
 */
record SidebarContent(
        boolean guidanceEnabled,
        Optional<String> campaignName,
        Optional<String> nextStep,
        List<QuestSidebarLayout.SidebarQuest> storyQuests,
        List<QuestSidebarLayout.SidebarQuest> pinnedQuests
) {
    SidebarContent {
        Objects.requireNonNull(campaignName, "campaignName");
        Objects.requireNonNull(nextStep, "nextStep");
        storyQuests = List.copyOf(storyQuests);
        pinnedQuests = List.copyOf(pinnedQuests);
    }

    /** @param wayfindingLine the current route line, ignored while guidance is switched off */
    QuestSidebarLayout.SidebarView view(Optional<String> wayfindingLine) {
        return QuestSidebarLayout.build(header(wayfindingLine), storyQuests, pinnedQuests,
                QuestSidebar.MAX_LINES);
    }

    private Optional<QuestSidebarLayout.Header> header(Optional<String> wayfindingLine) {
        if (!guidanceEnabled
                || campaignName.isEmpty() && nextStep.isEmpty() && wayfindingLine.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new QuestSidebarLayout.Header(campaignName, nextStep, wayfindingLine));
    }
}
