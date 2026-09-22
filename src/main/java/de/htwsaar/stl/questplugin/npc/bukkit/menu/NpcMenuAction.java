package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import java.util.List;

public sealed interface NpcMenuAction {

    String questKey();

    record QuestInteraction(String questKey) implements NpcMenuAction {}

    record ItemDelivery(String questKey, List<String> objectiveKeys) implements NpcMenuAction {

        public ItemDelivery {
            objectiveKeys = List.copyOf(objectiveKeys);
        }

    }

}
