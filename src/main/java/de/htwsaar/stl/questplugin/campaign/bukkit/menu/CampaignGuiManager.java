package de.htwsaar.stl.questplugin.campaign.bukkit.menu;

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

    public CampaignGuiMenu getOrCreate(UUID playerId) {
        return menus.computeIfAbsent(playerId, ignored -> new CampaignGuiMenu(itemFactory));
    }

    public Optional<CampaignGuiMenu> get(UUID playerId) {
        return Optional.ofNullable(menus.get(playerId));
    }

    public boolean isOpen(UUID playerId) {
        return menus.containsKey(playerId);
    }

    public void close(UUID playerId) {
        menus.remove(playerId);
    }
}
