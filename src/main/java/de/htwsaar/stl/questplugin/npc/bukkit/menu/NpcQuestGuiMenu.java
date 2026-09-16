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

    private static final int QUESTS_PER_PAGE = 18;
    private static final int PREVIOUS_PAGE_SLOT = 18;
    private static final int PAGE_INFO_SLOT = 22;
    private static final int NEXT_PAGE_SLOT = 26;

    private final Inventory inventory;
    private final QuestItemFactory itemFactory;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    @Getter
    private final String npcId;

    private int currentPage;
    private int maxPage;

    public NpcQuestGuiMenu(QuestItemFactory itemFactory, String npcId, Component title) {
        this.itemFactory = itemFactory;
        this.npcId = npcId;
        this.inventory = Bukkit.createInventory(this, 27, title);
    }

    public void render(List<QuestView> offers) {
        inventory.clear();
        slotToQuest.clear();

        maxPage = Math.max(0, (offers.size() - 1) / QUESTS_PER_PAGE);
        currentPage = Math.min(currentPage, maxPage);

        int start = currentPage * QUESTS_PER_PAGE;
        int end = Math.min(start + QUESTS_PER_PAGE, offers.size());

        int slot = 0;
        for (QuestView view : offers.subList(start, end)) {
            inventory.setItem(slot, itemFactory.createQuestItem(view));
            slotToQuest.put(slot, view.quest().getName());
            slot++;
        }

        renderNavigation();
    }

    public boolean isPageButton(int slot) {
        return slot == PREVIOUS_PAGE_SLOT || slot == NEXT_PAGE_SLOT;
    }

    public void changePage(int slot) {
        if (slot == PREVIOUS_PAGE_SLOT && currentPage > 0) {
            currentPage--;
        } else if (slot == NEXT_PAGE_SLOT && currentPage < maxPage) {
            currentPage++;
        }
    }

    private void renderNavigation() {
        if (currentPage > 0) {
            inventory.setItem(PREVIOUS_PAGE_SLOT, itemFactory.createPreviousPageItem());
        }
        if (currentPage < maxPage) {
            inventory.setItem(NEXT_PAGE_SLOT, itemFactory.createNextPageItem());
        }
        inventory.setItem(
                PAGE_INFO_SLOT,
                itemFactory.createPageItem(currentPage + 1, maxPage + 1)
        );
    }

    public String getQuestForSlot(int slot) {
        return slotToQuest.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
