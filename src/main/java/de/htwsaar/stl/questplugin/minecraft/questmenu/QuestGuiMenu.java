package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.minecraft.gui.Page;
import de.htwsaar.stl.questplugin.minecraft.gui.PaginatedMenu;
import de.htwsaar.stl.questplugin.minecraft.gui.Pagination;
import de.htwsaar.stl.questplugin.minecraft.questmenu.filter.QuestStatusFilter;
import de.htwsaar.stl.questplugin.minecraft.questmenu.filter.QuestScopeFilter;
import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestView;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.*;
import java.util.function.Predicate;

public class QuestGuiMenu implements InventoryHolder, PaginatedMenu {

    private final Pagination<QuestView> pagination = new Pagination<>();

    private final Inventory inventory;
    private final QuestItemFactory itemFactory;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    private final static int MAX_QUESTS_PER_PAGE = 45;

    private final static int FILTER_QUEST_SCOPE_SLOT = 48;
    private final static int FILTER_QUEST_STATUS_SLOT = 50;
    private final static int NEXT_PAGE = 53;
    private final static int PREVIOUS_PAGE = 45;

    private int currentPage = 0;

    private QuestStatusFilter statusFilter = QuestStatusFilter.ALL;
    private QuestScopeFilter scopeFilter = QuestScopeFilter.CURRENT;

    public QuestGuiMenu(QuestItemFactory questItemFactory) {
        this.inventory = Bukkit.createInventory(this, 54,
                Component.text("Quest Menu"));
        this.itemFactory = questItemFactory;
    }
    public void render(
            Map<String, Quest> quests,
            Map<String, QuestStatus> statuses,
            Map<String, QuestProgress> progressTrackers,
            RequirementContext requirementContext
    ) {
        inventory.clear();
        slotToQuest.clear();

        Predicate<QuestStatus> predicate = statusFilter.predicate();

        List<QuestView> filtered = quests.values().stream()
                .map(quest -> {
                    String questKey = quest.getId();
                    QuestStatus status = statuses.get(questKey);

                    QuestProgress tracker = progressTrackers.get(questKey);
                    Map<String, Integer> progress =
                            QuestProgress.asMapOrEmpty(tracker);

                    return new QuestView(
                            quest,
                            status,
                            progress,
                            requirementContext,
                            Map.of()
                    );
                })
                .filter(view -> predicate.test(view.status()))
                .sorted(Comparator.comparing(view -> view.quest().getName()))
                .toList();

        Page<QuestView> page = pagination.page(
                filtered,
                currentPage,
                MAX_QUESTS_PER_PAGE
        );

        currentPage = page.currentPage();

        for (int index = 0; index < page.entries().size(); index++) {
            QuestView view = page.entries().get(index);

            inventory.setItem(
                    index,
                    itemFactory.createQuestItem(view)
            );

            slotToQuest.put(
                    index,
                    view.quest().getId()
            );
        }

        renderNavigationBar(page);
        renderToolbar();
    }

    private void renderToolbar() {
        inventory.setItem(FILTER_QUEST_SCOPE_SLOT, itemFactory.createScopeFilterItem(scopeFilter));
        inventory.setItem(FILTER_QUEST_STATUS_SLOT, itemFactory.createFilterItem(statusFilter));
    }

    private void renderNavigationBar(Page<QuestView> page) {
        if (page.hasNextPage()) {
            inventory.setItem(
                    NEXT_PAGE,
                    itemFactory.createNextPageItem()
            );
        }

        if (page.hasPreviousPage()) {
            inventory.setItem(
                    PREVIOUS_PAGE,
                    itemFactory.createPreviousPageItem()
            );
        }
    }

    private void nextPage() {
        currentPage++;
    }

    private void previousPage() {
        if (currentPage > 0) {
            currentPage--;
        }
    }

    @Override
    public void changePage(int slot) {
        switch (slot) {
            case NEXT_PAGE -> nextPage();
            case PREVIOUS_PAGE -> previousPage();
        }
    }

    @Override
    public boolean isPageButton(int slot) {
        return slot == PREVIOUS_PAGE || slot == NEXT_PAGE;
    }

    public boolean isFilterButton(int slot) {
        return slot == FILTER_QUEST_STATUS_SLOT;
    }

    public boolean isScopeFilterButton(int slot) {
        return slot == FILTER_QUEST_SCOPE_SLOT;
    }

    public void forwardFilter() {
        currentPage = 0;
        this.statusFilter = this.statusFilter.next();
    }

    public void backwardFilter() {
        currentPage = 0;
        this.statusFilter = this.statusFilter.previous();
    }

    public void forwardScopeFilter() {
        currentPage = 0;
        scopeFilter = scopeFilter.next();
    }

    public void backwardScopeFilter() {
        currentPage = 0;
        scopeFilter = scopeFilter.previous();
    }

    public QuestScopeFilter getScopeFilter() {
        return scopeFilter;
    }

    public String getQuestForSlot(int slot) {
        return slotToQuest.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
