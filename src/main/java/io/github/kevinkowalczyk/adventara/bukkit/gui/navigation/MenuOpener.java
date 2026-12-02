package io.github.kevinkowalczyk.adventara.bukkit.gui.navigation;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * How a feature plugs one of its menus into the hub and the header tabs. Features register their
 * opener as a Spring bean in their {@code bukkit} layer; the kit never knows the feature itself.
 */
public interface MenuOpener {

    MenuTarget target();

    /** Opens the menu. Must be called in the player's context. */
    void open(Player player);

    /**
     * Short status for the hub tile, e.g. "2 ready to claim · 3 active". Called in the player's
     * context; must not block.
     */
    default Lore summary(UUID player) {
        return Lore.empty();
    }
}
