package io.github.kevinkowalczyk.adventara.quest.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrackedQuestsTest {

    private final TrackedQuests tracked = new TrackedQuests(Set.of("side", "defend"), Set.of("defend", "timber"));

    @Test
    void of_ShouldTellPinnedStoryAndHiddenQuestsApart() {
        assertThat(tracked.of("side")).isEqualTo(SidebarPresence.PINNED);
        assertThat(tracked.of("timber")).isEqualTo(SidebarPresence.STORY);
        assertThat(tracked.of("other")).isEqualTo(SidebarPresence.HIDDEN);
    }

    @Test
    void of_ShouldPreferTheStoryBecauseTheSidebarShowsTheQuestThere() {
        assertThat(tracked.of("defend")).isEqualTo(SidebarPresence.STORY);
    }
}
