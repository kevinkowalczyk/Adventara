package de.htwsaar.stl.questplugin.minecraft.menu;

import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class QuestGuiMenu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    public QuestGuiMenu() {
        this.inventory = Bukkit.createInventory(this, 54,
                Component.text("Quest Menu"));
    }

    public void render(Map<String, Quest> quests,
                       Map<String, QuestStatus> statuses,
                       Map<String, QuestProgress> progressTrackers
                       ) {

        inventory.clear();
        slotToQuest.clear();

        int slot = 0;

        for (Quest quest : quests.values()) {

            QuestStatus status = statuses.get(quest.getName());

            // String = objective name, Integer = progress
            Map<String, Integer> progress = Optional.ofNullable(progressTrackers.get(quest.getName()))
                    .map(QuestProgress::asMap)
                    .orElse(Collections.emptyMap());

            inventory.setItem(slot,
                    buildItem(quest, status, progress));

            slotToQuest.put(slot, quest.getName());
            slot++;
        }
    }

    public ItemStack buildItem(Quest quest,
                               QuestStatus questStatus,
                               Map<String, Integer> progress) {
        ItemStack questStack = new ItemStack(Material.ZOMBIE_HEAD);

        ItemMeta questMeta = questStack.getItemMeta();

        var nameTextColor = switch (questStatus) {
            case COMPLETED -> NamedTextColor.GREEN;
            case READY -> NamedTextColor.YELLOW;
            case ACTIVE -> NamedTextColor.BLUE;
            case LOCKED -> NamedTextColor.DARK_GRAY;
            case UNLOCKED -> NamedTextColor.DARK_GREEN;
        };

        questMeta.displayName(Component.text(quest.getName(), nameTextColor));

        questMeta.lore(setDescription(quest, questStatus, progress, nameTextColor));

        questStack.setItemMeta(questMeta);

        return questStack;
    }

    // TODO: Refactor
    private List<Component> setDescription(Quest quest,
                                           QuestStatus questStatus,
                                           Map<String, Integer> progress,
                                           NamedTextColor color) {

        List<Component> components = new ArrayList<>();

        components.add(Component.text("Type: " + quest.getQuestType().toString(),  color));
        components.add(Component.text("Status: " + questStatus.toString(), color));
        components.add(Component.text("Description: " + quest.getDescription(), color));

        for (Objective o : quest.getObjectives()) {
            int current = progress.getOrDefault(o.getTitle(), 0);
            components.add(Component.text(
                    "- Title: " + o.getTitle(), color));
            components.add(Component.text(
                    "  Target: " + upperCaseFirstLetter(o.getTarget().toString()), color));
            components.add(Component.text(
                    "  Progress: " + current + "/" + o.getAmount(), color));
        }

        int rewards = quest.getRewards().size();

        if (rewards == 1) {
            components.add(Component.text("Reward: " , color));
        } else if (rewards >= 2) {
            components.add(Component.text("Rewards: ", color));
        }

        for (Reward reward : quest.getRewards()) {
            components.add(Component.text(
                   "- " + reward.getAmount() + " " + upperCaseFirstLetter(reward.getName().toString()), color));
        }

        int requirements = quest.getRequiredQuests().size();

        if (requirements == 1) {
            components.add(Component.text("Requirement: " , color));
        } else if (requirements >= 2) {
            components.add(Component.text("Requirements: ", color));
        }

        for (String requirement : quest.getRequiredQuests()) {
            components.add(Component.text("- " + requirement, color));
        }
        return components;
    }

    private String upperCaseFirstLetter(String str) {
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    public String getQuestForSlot(int slot) {
        return slotToQuest.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}