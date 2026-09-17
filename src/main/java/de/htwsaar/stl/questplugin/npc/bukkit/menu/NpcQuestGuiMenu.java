package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import de.htwsaar.stl.questplugin.minecraft.gui.Page;
import de.htwsaar.stl.questplugin.minecraft.gui.PaginatedMenu;
import de.htwsaar.stl.questplugin.minecraft.gui.Pagination;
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

public class NpcQuestGuiMenu implements InventoryHolder, PaginatedMenu {

    private static final int QUESTS_PER_PAGE = 18;
    private static final int PREVIOUS_PAGE_SLOT = 18;
    private static final int PAGE_INFO_SLOT = 22;
    private static final int NEXT_PAGE_SLOT = 26;

    private final Pagination<QuestView> pagination = new Pagination<>();
    private final Inventory inventory;
    private final QuestItemFactory itemFactory;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    @Getter
    private final String npcId;

    private int currentPage;

    public NpcQuestGuiMenu(QuestItemFactory itemFactory, String npcId, Component title) {
        this.itemFactory = itemFactory;
        this.npcId = npcId;
        this.inventory = Bukkit.createInventory(this, 27, title);
    }

    public void render(List<QuestView> offers) {
        inventory.clear();
        slotToQuest.clear();

        Page<QuestView> page = pagination.page(offers, currentPage, QUESTS_PER_PAGE);
        currentPage = page.currentPage();

        int slot = 0;
        for (QuestView view : page.entries()) {
            inventory.setItem(slot, itemFactory.createQuestItem(view));
            slotToQuest.put(slot, view.quest().getName());
            slot++;
        }

        renderNavigation(page);
    }

    @Override
    public boolean isPageButton(int slot) {
        return slot == PREVIOUS_PAGE_SLOT || slot == NEXT_PAGE_SLOT;
    }

    @Override
    public void changePage(int slot) {
        if (slot == PREVIOUS_PAGE_SLOT && currentPage > 0) {
            currentPage--;
        } else if (slot == NEXT_PAGE_SLOT) {
            currentPage++;
        }
    }

    private void renderNavigation(Page<QuestView> page) {
        if (page.hasPreviousPage()) {
            inventory.setItem(PREVIOUS_PAGE_SLOT, itemFactory.createPreviousPageItem());
        }
        if (page.hasNextPage()) {
            inventory.setItem(NEXT_PAGE_SLOT, itemFactory.createNextPageItem());
        }
        inventory.setItem(
                PAGE_INFO_SLOT,
                itemFactory.createPageItem(page.currentPage() + 1, page.maxPage() + 1)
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
