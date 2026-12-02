package io.github.kevinkowalczyk.adventara.bukkit.gui.hub;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import java.util.Objects;

/**
 * The large story banner at the top of the hub.
 *
 * @param title banner name, e.g. the tracked campaign
 * @param lore story progress and the next step
 * @param focus whether the banner glints because there is a concrete next step
 */
public record HubBanner(String title, Lore lore, boolean focus) {

    public HubBanner {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(lore, "lore");
    }
}
