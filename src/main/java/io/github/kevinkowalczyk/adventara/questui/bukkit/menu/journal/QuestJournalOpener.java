package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenus;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Plugs the quest journal into the hub and the header tabs. */
@Component
@RequiredArgsConstructor
public class QuestJournalOpener implements MenuOpener {

    private final QuestMenus menus;
    private final QuestStatusQuery statusQuery;

    @Override
    public MenuTarget target() {
        return MenuTarget.JOURNAL;
    }

    @Override
    public void open(Player player) {
        menus.openJournal(player);
    }

    @Override
    public Lore summary(UUID player) {
        return QuestJournalSummary.of(statusQuery.allFor(player).statuses().values());
    }
}
