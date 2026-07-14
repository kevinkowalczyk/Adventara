package de.htwsaar.stl.questplugin.minecraft.menu;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.RequestAllQuestsEvent;
import de.htwsaar.stl.questplugin.events.SendAllQuestsEvent;
import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.service.status.QuestStatus;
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
    private final EventBus eventBus;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    public QuestGuiMenu(UUID player, EventBus eventBus) {
        this.player = player;
        this.eventBus = eventBus;
        eventBus.register(this);
        eventBus.post(new RequestAllQuestsEvent(player));
    }

    public Inventory build(Map<String, Quest> quests, Map<String, QuestStatus> questStatuses) {
        Inventory inventory = Bukkit.createInventory(this, 6 * 9, Component.text("Quests Menu"));

        int slot = 0;
        for (Quest quest : quests.values()) {
            QuestStatus status = questStatuses.get(quest.getName());
            inventory.setItem(slot, buildItem(quest, status));
            slotToQuest.put(slot, quest.getName());
            slot++;
        }

        return inventory;
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void receiveAllQuests(SendAllQuestsEvent event) {
        if (event.getPlayer() == player) {
            var quests = event.getQuests();
            var questStatuses = event.getQuestStatuses();
            Bukkit.getPlayer(event.getPlayer())
                    .openInventory(this.build(quests,
                            questStatuses)
            );
        }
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