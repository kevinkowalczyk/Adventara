package de.htwsaar.stl.adventara.quest.bukkit.menu.journal;

import de.htwsaar.stl.adventara.bukkit.gui.lore.Lore;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuOpener;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuTarget;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.quest.bukkit.menu.QuestMenus;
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
        return QuestJournalSummary.of(statusQuery.allFor(player).values());
    }
}
