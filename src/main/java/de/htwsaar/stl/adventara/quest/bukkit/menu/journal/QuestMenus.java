package de.htwsaar.stl.adventara.quest.bukkit.menu.journal;

import de.htwsaar.stl.adventara.bukkit.gui.AdventaraMenu;
import de.htwsaar.stl.adventara.bukkit.gui.MenuNavigator;
import de.htwsaar.stl.adventara.quest.bukkit.menu.QuestMenuActions;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Creates the quest menus with their collaborators. All methods run in the player's context. */
@Component
@RequiredArgsConstructor
@Getter
public class QuestMenus {

    private final MenuNavigator navigator;
    private final QuestJournalService journal;
    private final QuestMenuActions actions;

    public void openJournal(Player player) {
        new QuestJournalMenu(player, this).open(player);
    }

    /**
     * @param npcId the NPC whose menu the details were opened from, if any
     * @param parent the menu the back button returns to
     */
    public void openDetail(Player player, String questId, Optional<String> npcId, AdventaraMenu parent) {
        new QuestDetailMenu(player, questId, npcId, parent, this).open(player);
    }

    public void openGuidance(Player player, AdventaraMenu parent) {
        new QuestGuidanceMenu(player, parent, this).open(player);
    }
}
