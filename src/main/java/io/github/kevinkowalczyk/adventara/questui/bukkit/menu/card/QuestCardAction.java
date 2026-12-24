package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.bukkit.gui.ClickKind;
import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuHint;

/** What a click on a quest card does; each action owns its click and hint label. */
public enum QuestCardAction {
    OPEN_DETAILS(ClickKind.LEFT, "Open details"),
    TRACK(ClickKind.RIGHT, "Track"),
    UNTRACK(ClickKind.RIGHT, "Untrack"),
    ACCEPT(ClickKind.SHIFT_LEFT, "Accept"),
    CLAIM(ClickKind.SHIFT_LEFT, "Claim rewards"),
    DELIVER(ClickKind.SHIFT_LEFT, "Deliver");

    private final ClickKind click;
    private final String label;

    QuestCardAction(ClickKind click, String label) {
        this.click = click;
        this.label = label;
    }

    public ClickKind click() {
        return click;
    }

    public String label() {
        return label;
    }

    public MenuHint hint() {
        return new MenuHint(click, label);
    }
}
