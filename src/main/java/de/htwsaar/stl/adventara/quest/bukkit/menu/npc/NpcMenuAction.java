package de.htwsaar.stl.adventara.quest.bukkit.menu.npc;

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
