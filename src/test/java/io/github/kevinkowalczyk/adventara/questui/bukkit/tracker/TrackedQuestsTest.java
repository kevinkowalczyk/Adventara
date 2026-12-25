package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrackedQuestsTest {

    private final TrackedQuests tracked = new TrackedQuests(Set.of(QuestId.of("side"), QuestId.of("defend")), Set.of(QuestId.of("defend"), QuestId.of("timber")));

    @Test
    void tellsPinnedStoryAndHiddenQuestsApart() {
        // Act
        SidebarPresence pinned = tracked.of(QuestId.of("side"));
        SidebarPresence story = tracked.of(QuestId.of("timber"));
        SidebarPresence hidden = tracked.of(QuestId.of("other"));

        // Assert
        assertThat(pinned).isEqualTo(SidebarPresence.PINNED);
        assertThat(story).isEqualTo(SidebarPresence.STORY);
        assertThat(hidden).isEqualTo(SidebarPresence.HIDDEN);
    }

    @Test
    void prefersTheStoryBecauseTheSidebarShowsTheQuestThere() {
        // Act
        SidebarPresence presence = tracked.of(QuestId.of("defend"));

        // Assert
        assertThat(presence).isEqualTo(SidebarPresence.STORY);
    }
}
