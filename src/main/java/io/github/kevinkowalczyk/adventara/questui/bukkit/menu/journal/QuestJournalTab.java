package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.StatusStyle;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Set;

/** The journal's status tabs in header order. */
public enum QuestJournalTab {
    READY_AND_ACTIVE("Ready & Active", StatusStyle.READY, Set.of(QuestStatus.READY, QuestStatus.ACTIVE)),
    AVAILABLE("Available", StatusStyle.AVAILABLE, Set.of(QuestStatus.UNLOCKED)),
    LOCKED("Locked", StatusStyle.LOCKED, Set.of(QuestStatus.LOCKED)),
    COMPLETED("Completed", StatusStyle.DONE, Set.of(QuestStatus.COMPLETED));

    private final String label;
    private final StatusStyle style;
    private final Set<QuestStatus> statuses;

    QuestJournalTab(String label, StatusStyle style, Set<QuestStatus> statuses) {
        this.label = label;
        this.style = style;
        this.statuses = statuses;
    }

    /** @return label including the status symbol, e.g. "★ Ready & Active" */
    public String title() {
        return style.symbol() + " " + label;
    }

    public StatusStyle style() {
        return style;
    }

    public boolean shows(QuestStatus status) {
        return statuses.contains(status);
    }
}
