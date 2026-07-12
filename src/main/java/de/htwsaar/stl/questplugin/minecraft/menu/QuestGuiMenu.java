package de.htwsaar.stl.questplugin.minecraft.menu;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.service.status.QuestStatus;
import de.htwsaar.stl.questplugin.service.status.QuestStatusService;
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

    private final UUID player;
    private final Map<String, Quest> quests;
    private final QuestStatusService questStatusService;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    public QuestGuiMenu(UUID player, Map<String, Quest> quests, QuestStatusService questStatusService) {
        this.player = player;
        this.quests = quests;
        this.questStatusService = questStatusService;
    }

    public Inventory build() {
        Inventory inventory = Bukkit.createInventory(this, 6 * 9, Component.text("Quests Menu"));

        int slot = 0;
        for (Quest quest : quests.values()) {
            QuestStatus status = questStatusService.getQuestStatus(player, quest.getName());
            inventory.setItem(slot, buildItem(quest, status));
            slotToQuest.put(slot, quest.getName());
            slot++;
        }

        return inventory;
    }

    public String getQuestNameForSlot(int slot) {
        return slotToQuest.get(slot);
    }


    private ItemStack buildItem(Quest quest, QuestStatus questStatus) {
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

        questMeta.lore(getDescriptionComponents(quest, questStatus, nameTextColor));

        questStack.setItemMeta(questMeta);

        return questStack;
    }

    private List<? extends Component> getDescriptionComponents(Quest quest, QuestStatus questStatus, NamedTextColor color) {
        List<Component> components = new ArrayList<>();

        components.add(Component.text("Type: " + quest.getQuestType().toString(),  color));
        components.add(Component.text("Status: " + questStatus.toString(), color));
        components.add(Component.text("Description: " + quest.getDescription(), color));
        for (Objective o : quest.getObjectives()) {
            components.add(Component.text(
                    "- Title: " + o.getTitle() +
                            "  Amount: " + o.getAmount() +
                            "  Target: " + o.getTarget()
                    , color).appendNewline()
            );
        }
        for (String requirement : quest.getRequiredQuests()) {
            components.add(Component.text(requirement, color));
        }
        return components;
    }

    @Override
    public Inventory getInventory() {
        return null; // not needed
    }
}