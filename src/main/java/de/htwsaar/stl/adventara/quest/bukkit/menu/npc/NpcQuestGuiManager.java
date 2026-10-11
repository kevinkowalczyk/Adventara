package de.htwsaar.stl.adventara.quest.bukkit.menu.npc;

import de.htwsaar.stl.adventara.quest.bukkit.menu.QuestItemFactory;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class NpcQuestGuiManager {

    private final Map<UUID, NpcQuestGuiMenu> openMenus = new ConcurrentHashMap<>();
    private final QuestItemFactory itemFactory;

    public NpcQuestGuiMenu open(UUID player, String npcId, Component title) {
        NpcQuestGuiMenu menu = new NpcQuestGuiMenu(itemFactory, npcId, title);
        openMenus.put(player, menu);
        return menu;
    }

    public Optional<NpcQuestGuiMenu> get(UUID player) {
        return Optional.ofNullable(openMenus.get(player));
    }

    public void close(UUID player, NpcQuestGuiMenu menu) {
        openMenus.remove(player, menu);
    }
}