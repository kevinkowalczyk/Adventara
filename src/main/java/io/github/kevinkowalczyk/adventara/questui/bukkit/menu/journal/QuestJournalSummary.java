package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Collection;

/** The journal's hub tile text, e.g. "2 ready to claim · 3 active". */
final class QuestJournalSummary {

    static final String NOTHING_ACTIVE = "No quests in progress.";

    private QuestJournalSummary() {
    }

    static Lore of(Collection<QuestStatus> statuses) {
        long ready = statuses.stream().filter(QuestStatus.READY::equals).count();
        long active = statuses.stream().filter(QuestStatus.ACTIVE::equals).count();
        if (ready == 0 && active == 0) {
            return new LoreBuilder().text(NOTHING_ACTIVE).build();
        }
        return new LoreBuilder()
                .text(ready + " ready to claim · " + active + " active",
                        ready > 0 ? MenuColor.READY : MenuColor.ACTIVE)
                .build();
    }
}
