package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import java.util.Objects;
import java.util.Set;

/**
 * The quests on a player's sidebar: manual pins and the tracked story's active quests. The story
 * wins when a quest is both, because the sidebar shows it in the story block.
 */
public record TrackedQuests(Set<QuestId> pinned, Set<QuestId> story) {

    public static final TrackedQuests NONE = new TrackedQuests(Set.of(), Set.of());

    public TrackedQuests {
        pinned = Set.copyOf(Objects.requireNonNull(pinned, "pinned"));
        story = Set.copyOf(Objects.requireNonNull(story, "story"));
    }

    public SidebarPresence of(QuestId questId) {
        if (story.contains(questId)) {
            return SidebarPresence.STORY;
        }
        return pinned.contains(questId) ? SidebarPresence.PINNED : SidebarPresence.HIDDEN;
    }
}
