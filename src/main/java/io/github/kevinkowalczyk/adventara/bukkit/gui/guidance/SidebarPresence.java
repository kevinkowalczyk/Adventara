package io.github.kevinkowalczyk.adventara.bukkit.gui.guidance;

/** Whether and why a quest appears on the player's sidebar. */
public enum SidebarPresence {
    /** Not on the sidebar; an active quest can be pinned. */
    HIDDEN,
    /** Pinned manually; can be unpinned. */
    PINNED,
    /** Shown automatically as an active quest of the tracked story; not pinned separately. */
    STORY;

    public boolean shown() {
        return this != HIDDEN;
    }
}
