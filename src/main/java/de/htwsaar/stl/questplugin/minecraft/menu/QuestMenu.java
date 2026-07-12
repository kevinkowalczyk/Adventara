package de.htwsaar.stl.questplugin.minecraft.menu;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.RequestAllQuestsEvent;
import de.htwsaar.stl.questplugin.events.SendAllQuestsEvent;
import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class QuestMenu implements InventoryHolder {

    private final Player player;
    private final EventBus eventBus;
    private Inventory inventory;
    private Map<String, Quest> currentQuests;
    private Map<String, QuestStatus> currentQuestStatuses;

    public QuestMenu(Player player, EventBus eventBus) {
        this.player = player;
        this.eventBus = eventBus;
        this.inventory = Bukkit.createInventory(this, 6 * 9, Component.text("AdminTools Menu"));
        eventBus.register(this);
        eventBus.post(new RequestAllQuestsEvent(player.getUniqueId()));
    }

    @Subscribe
    public void receiveAllQuests(SendAllQuestsEvent sendAllQuestsEvent) {
        currentQuests = sendAllQuestsEvent.getQuests();
        currentQuestStatuses = sendAllQuestsEvent.getQuestStatuses();
        showInventory();
    }

    public void destroy() {
        eventBus.unregister(this);
    }

    private void buildInventory() {
        inventory.clear();

        List<ItemStack> itemStacks = new ArrayList<>();

        currentQuests.values()
                .stream()
                .limit(5 * 9)
                .forEach(currentQuest -> {
                    itemStacks.add(
                            getItem(currentQuest, currentQuestStatuses.get(currentQuest.getName()))
                    );
                });

        inventory.setContents(itemStacks.toArray(new ItemStack[0]));

    }

    private ItemStack getItem(Quest quest, QuestStatus questStatus) {
        ItemStack questStack = new ItemStack(Material.ZOMBIE_HEAD);

        ItemMeta questMeta = questStack.getItemMeta();

        var nameTextColor = switch (questStatus) {
            case COMPLETED -> NamedTextColor.GREEN;
            case READY -> NamedTextColor.YELLOW;
            case ACTIVE -> NamedTextColor.BLUE;
            case LOCKED -> NamedTextColor.DARK_GRAY;
            case UNLOCKED -> NamedTextColor.DARK_GREEN;
        };

        questMeta.displayName(Component.text(quest.getName(),  nameTextColor));

        questMeta.lore(getDescriptionComponents(quest, questStatus, nameTextColor));

        questStack.setItemMeta(questMeta);

        return questStack;
    }

    private List<? extends Component> getDescriptionComponents(Quest quest, QuestStatus questStatus, NamedTextColor color) {
        List<Component> components = new ArrayList<>();

        components.add(Component.text(questStatus.toString(), color));
        components.add(Component.text(quest.getDescription(), color));
        for (Objective o : quest.getObjectives()) {
            components.add(Component.text(
                    "- Title: " + o.getTitle() +
                    "  Amount: " + o.getAmount() +
                    "  Target: " + o.getTarget()
                    , color)
            );
        }
        return components;
    }

    private void showInventory() {
        buildInventory();
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}