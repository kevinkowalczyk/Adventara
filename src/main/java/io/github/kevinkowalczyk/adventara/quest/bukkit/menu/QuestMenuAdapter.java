package io.github.kevinkowalczyk.adventara.quest.bukkit.menu;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.QuestGuidanceActions;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.QuestDetailOpener;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.QuestMenus;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Exposes only the quest menu operations consumed by the shared story menus. */
@Component
@RequiredArgsConstructor
public class QuestMenuAdapter implements QuestDetailOpener, QuestGuidanceActions {

    private final QuestMenus menus;
    private final QuestMenuActions actions;

    @Override
    public void openDetail(Player player, String questId, AdventaraMenu parent) {
        menus.openDetail(player, QuestId.of(questId), Optional.empty(), parent);
    }

    @Override
    public void interact(Player player, String questId, Runnable afterAction) {
        actions.interact(player, QuestId.of(questId), afterAction);
    }

    @Override
    public void toggleTracking(Player player, String questId, Runnable afterAction) {
        actions.toggleTracking(player, QuestId.of(questId), afterAction);
    }

    @Override
    public SidebarPresence sidebarPresence(Player player, String questId) {
        return actions.trackedQuests(player).of(QuestId.of(questId));
    }
}
