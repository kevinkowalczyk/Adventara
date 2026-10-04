package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Owns the currently open campaign inventory for each player. */
@Component
@RequiredArgsConstructor
public class CampaignGuiManager {

    private final Map<UUID, CampaignGuiMenu> menus = new ConcurrentHashMap<>();
    private final CampaignItemFactory itemFactory;

    /** Creates a fresh inventory holder for each opening, replacing only this player's previous menu. */
    public CampaignGuiMenu open(UUID playerId) {
        CampaignGuiMenu menu = new CampaignGuiMenu(itemFactory);
        menus.put(playerId, menu);
        return menu;
    }

    public Optional<CampaignGuiMenu> get(UUID playerId) {
        return Optional.ofNullable(menus.get(playerId));
    }

    public boolean isOpen(UUID playerId) {
        return menus.containsKey(playerId);
    }

    public void close(UUID playerId, CampaignGuiMenu menu) {
        menus.remove(playerId, menu);
    }
}
