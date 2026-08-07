package de.htwsaar.stl.questplugin.minecraft.menu;

import de.htwsaar.stl.questplugin.minecraft.menu.filter.QuestFilter;
import de.htwsaar.stl.questplugin.minecraft.menu.view.QuestView;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.quest.model.Quest;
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
    private final static int FILTER_SLOT = 49;

    private QuestFilter filter = QuestFilter.ALL;

    public QuestGuiMenu(QuestItemFactory questItemFactory) {
        this.inventory = Bukkit.createInventory(this, 54,
                Component.text("Quest Menu"));
        this.itemFactory = questItemFactory;
    }

    public void render(Map<String, Quest> quests,
                       Map<String, QuestStatus> statuses,
                       Map<String, QuestProgress> progressTrackers,
                       Set<String> completedQuests
                       ) {

        inventory.clear();
        slotToQuest.clear();

        Predicate<QuestStatus> predicate = filter.predicate();

        List<QuestView> views = quests.values().stream()
                .map(quest -> {
                    QuestStatus status = statuses.get(quest.getName());

                    QuestProgress tracker = progressTrackers.get(quest.getName());
                    Map<String, Integer> progress = tracker != null
                            ? tracker.asMap()
                            : Collections.emptyMap();

                    return new QuestView(quest, status, progress, completedQuests);
                })
                .filter(view -> predicate.test(view.status()))
                .toList();

        int slot = 0;
        for (QuestView view : views) {
            inventory.setItem(slot,
                    itemFactory.createQuestItem(view));

            slotToQuest.put(slot, view.quest().getName());
            slot++;
        }
        renderToolbar();
    }

    private void renderToolbar() {
        inventory.setItem(FILTER_SLOT, itemFactory.createFilterItem(filter));
    }

    public boolean isFilterButton(int slot) {
        return slot == FILTER_SLOT;
    }

    public void forwardFilter() {
        this.filter = this.filter.next();
    }

    public void backwardFilter() {
        this.filter = this.filter.previous();
    }

    public String getQuestForSlot(int slot) {
        return slotToQuest.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}