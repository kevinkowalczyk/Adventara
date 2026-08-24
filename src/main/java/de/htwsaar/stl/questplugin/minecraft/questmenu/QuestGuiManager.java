package de.htwsaar.stl.questplugin.minecraft.questmenu;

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

    public QuestGuiMenu getOrCreate(UUID player) {
        return questGuiMenu.computeIfAbsent(player,
                k -> new QuestGuiMenu(questItemFactory));
    }

    public Optional<QuestGuiMenu> get(UUID player) {
        return Optional.ofNullable(questGuiMenu.get(player));
    }

    public boolean isOpen(UUID player) {
        return questGuiMenu.containsKey(player);
    }

    public void close(UUID player) {
        questGuiMenu.remove(player);
    }
}