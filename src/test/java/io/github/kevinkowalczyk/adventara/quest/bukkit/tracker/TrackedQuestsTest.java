package io.github.kevinkowalczyk.adventara.quest.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrackedQuestsTest {

    private final TrackedQuests tracked = new TrackedQuests(Set.of(QuestId.of("side"), QuestId.of("defend")), Set.of(QuestId.of("defend"), QuestId.of("timber")));

    @Test
    void of_ShouldTellPinnedStoryAndHiddenQuestsApart() {
        assertThat(tracked.of(QuestId.of("side"))).isEqualTo(SidebarPresence.PINNED);
        assertThat(tracked.of(QuestId.of("timber"))).isEqualTo(SidebarPresence.STORY);
        assertThat(tracked.of(QuestId.of("other"))).isEqualTo(SidebarPresence.HIDDEN);
    }

    @Test
    void of_ShouldPreferTheStoryBecauseTheSidebarShowsTheQuestThere() {
        assertThat(tracked.of(QuestId.of("defend"))).isEqualTo(SidebarPresence.STORY);
    }
}
