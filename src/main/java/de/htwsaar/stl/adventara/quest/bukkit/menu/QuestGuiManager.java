package de.htwsaar.stl.adventara.quest.bukkit.menu;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class QuestGuiManager {

    private final Map<UUID, QuestGuiMenu> questGuiMenu = new ConcurrentHashMap<>();
    private final QuestItemFactory questItemFactory;

    public QuestGuiManager(QuestItemFactory questItemFactory) {
        this.questItemFactory = questItemFactory;
    }

    /** Creates a fresh inventory holder for each opening, replacing only this player's previous menu. */
    public QuestGuiMenu open(UUID player) {
        QuestGuiMenu menu = new QuestGuiMenu(questItemFactory);
        questGuiMenu.put(player, menu);
        return menu;
    }

    public Optional<QuestGuiMenu> get(UUID player) {
        return Optional.ofNullable(questGuiMenu.get(player));
    }

    public boolean isOpen(UUID player) {
        return questGuiMenu.containsKey(player);
    }

    public void close(UUID player, QuestGuiMenu menu) {
        questGuiMenu.remove(player, menu);
    }
}