package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import de.htwsaar.stl.questplugin.minecraft.questmenu.QuestItemFactory;
import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestView;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NpcQuestGuiMenu implements InventoryHolder {

    private final Inventory inventory;
    private final QuestItemFactory itemFactory;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    @Getter
    private final String npcId;

    public NpcQuestGuiMenu(QuestItemFactory itemFactory, String npcId, Component title) {
        this.itemFactory = itemFactory;
        this.npcId = npcId;
        this.inventory = Bukkit.createInventory(this, 27, title);
    }

    public void render(List<QuestView> offers) {
        inventory.clear();
        slotToQuest.clear();

        int slot = 0;
        for (QuestView view : offers) {
            inventory.setItem(slot, itemFactory.createQuestItem(view));
            slotToQuest.put(slot, view.quest().getName());
            slot++;
        }
    }

    public String getQuestForSlot(int slot) {
        return slotToQuest.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}