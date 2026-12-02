package io.github.kevinkowalczyk.adventara.bukkit.gui.navigation;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Opens menus by {@link MenuTarget}. Openers are resolved lazily, so menus that navigate can
 * themselves depend on the navigator.
 */
@Component
public class MenuNavigator {

    static final String MISSING_MENU = "This menu is not available.";

    private final ObjectProvider<MenuOpener> openers;
    private final MenuFeedback feedback;

    public MenuNavigator(ObjectProvider<MenuOpener> openers, MenuFeedback feedback) {
        this.openers = openers;
        this.feedback = feedback;
    }

    /** Opens the target menu. Must be called in the player's context. */
    public void open(Player player, MenuTarget target) {
        opener(target).ifPresentOrElse(
                opener -> opener.open(player),
                () -> feedback.error(player, MISSING_MENU));
    }

    /** Opens the target menu for an online player; must be called in the player's context. */
    public void open(UUID playerId, MenuTarget target) {
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            open(player, target);
        }
    }

    public Optional<MenuOpener> opener(MenuTarget target) {
        return openers.orderedStream().filter(opener -> opener.target() == target).findFirst();
    }

    /** @return the registered section menus in tab order, without the hub */
    public List<MenuOpener> sections() {
        return openers.orderedStream()
                .filter(opener -> opener.target() != MenuTarget.HUB)
                .sorted(Comparator.comparing(MenuOpener::target))
                .toList();
    }
}
