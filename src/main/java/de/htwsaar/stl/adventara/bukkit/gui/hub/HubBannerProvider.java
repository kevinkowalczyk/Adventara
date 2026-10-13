package de.htwsaar.stl.adventara.bukkit.gui.hub;

import java.util.UUID;
import org.bukkit.entity.Player;

/** Lets the story feature fill the hub banner without the hub knowing that feature. */
public interface HubBannerProvider {

    /** Builds the banner in the player's context; must not block. */
    HubBanner banner(UUID player);

    /** Reacts to a click on the banner. Called in the player's context. */
    void open(Player player);
}
