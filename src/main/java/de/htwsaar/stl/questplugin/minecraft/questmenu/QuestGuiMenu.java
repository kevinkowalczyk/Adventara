package de.htwsaar.stl.questplugin.minecraft.questmenu;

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

public class QuestGuiMenu implements InventoryHolder {

    private final Inventory inventory;
    private final QuestItemFactory itemFactory;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    private final static int MAX_QUESTS_PER_PAGE = 45;

    private final static int FILTER_QUEST_SCOPE_SLOT = 48;
    private final static int FILTER_QUEST_STATUS_SLOT = 50;
    private final static int NEXT_PAGE = 53;
    private final static int PREVIOUS_PAGE = 45;

    private int currentPage = 0;
    private int maxPage = 0;

    private QuestStatusFilter statusFilter = QuestStatusFilter.ALL;
    private QuestScopeFilter scopeFilter = QuestScopeFilter.CURRENT;

    public QuestGuiMenu(QuestItemFactory questItemFactory) {
        this.inventory = Bukkit.createInventory(this, 54,
                Component.text("Quest Menu"));
        this.itemFactory = questItemFactory;
    }

    public void render(Map<String, Quest> quests,
                       Map<String, QuestStatus> statuses,
                       Map<String, QuestProgress> progressTrackers,
                       RequirementContext requirementContext
                       ) {

        inventory.clear();
        slotToQuest.clear();

        Predicate<QuestStatus> predicate = statusFilter.predicate();

        List<QuestView> filtered = quests.values().stream()
                .map(quest -> {
                    QuestStatus status = statuses.get(quest.getName());

                    QuestProgress tracker = progressTrackers.get(quest.getName());
                    Map<String, Integer> progress = QuestProgress.asMapOrEmpty(tracker);

                    return new QuestView(quest, status, progress, requirementContext, Map.of());
                })
                .filter(view -> predicate.test(view.status()))
                .sorted(Comparator.comparing(view -> view.quest().getName()))
                .toList();

        this.maxPage = Math.max(
                0,
                (int) Math.ceil((double) filtered.size() / (double) MAX_QUESTS_PER_PAGE) - 1
        );

        if (currentPage > maxPage) {
            currentPage = maxPage;
        }

        int start = currentPage * MAX_QUESTS_PER_PAGE;
        int end = Math.min(start + MAX_QUESTS_PER_PAGE, filtered.size());

        List<QuestView> views = filtered.subList(start, end);

        int slot = 0;
        for (QuestView view : views) {
            inventory.setItem(slot,
                    itemFactory.createQuestItem(view));

            slotToQuest.put(slot, view.quest().getName());
            slot++;
        }

        renderNavigationBar();
        renderToolbar();
    }

    private void renderToolbar() {
        inventory.setItem(FILTER_QUEST_SCOPE_SLOT, itemFactory.createScopeFilterItem(scopeFilter));
        inventory.setItem(FILTER_QUEST_STATUS_SLOT, itemFactory.createFilterItem(statusFilter));
    }

    private void renderNavigationBar() {
        if (currentPage < maxPage) {
            inventory.setItem(NEXT_PAGE, itemFactory.createNextPageItem());
        }

        if (currentPage > 0) {
            inventory.setItem(PREVIOUS_PAGE, itemFactory.createPreviousPageItem());
        }
    }

    private void nextPage() {
        if (currentPage + 1 <= maxPage) {
            currentPage++;
        }
    }

    private void previousPage() {
        if (currentPage >= 1) {
            currentPage--;
        }
    }

    public void changePage(int slot) {
        switch (slot) {
            case NEXT_PAGE -> nextPage();
            case PREVIOUS_PAGE -> previousPage();
        }
    }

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
