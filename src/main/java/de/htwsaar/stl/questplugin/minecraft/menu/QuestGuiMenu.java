package de.htwsaar.stl.questplugin.minecraft.menu;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.QuestRequest;
import de.htwsaar.stl.questplugin.events.RefreshQuestMenuEvent;
import de.htwsaar.stl.questplugin.events.SendQuestResponse;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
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

    private final UUID player;
    private final EventBus eventBus;
    private final Map<Integer, String> slotToQuest = new HashMap<>();
    private final QuestProgressService progressService;
    private Inventory inventory;

    public QuestGuiMenu(UUID player, EventBus eventBus, QuestProgressService progressService) {
        this.player = player;
        this.eventBus = eventBus;
        this.progressService = progressService;
    }

    public void open() {
        eventBus.register(this);
        eventBus.post(new QuestRequest(player));
    }

    public void close() {
        eventBus.unregister(this);
    }

    private void build(Map<String, Quest> quests, Map<String, QuestStatus> questStatuses) {
        inventory = Bukkit.createInventory(this, 6 * 9, Component.text("Quests Menu"));

        slotToQuest.clear();
        int slot = 0;
        for (Quest quest : quests.values()) {
            QuestStatus status = questStatuses.get(quest.getName());
            inventory.setItem(slot, buildItem(quest, status));
            slotToQuest.put(slot, quest.getName());
            slot++;
        }
    }

    @Subscribe
    private void onRefresh(RefreshQuestMenuEvent event) {

        if (!event.getPlayer().equals(player)) {
            return;
        }

        eventBus.post(new QuestRequest(player));
    }

    @Subscribe
    @SuppressWarnings("unused")
    private void receiveAllQuests(SendQuestResponse event) {
        if (event.getPlayer() == player) {
            var quests = event.getQuests();
            var questStatuses = event.getQuestStatuses();
            build(quests, questStatuses);
            Bukkit.getPlayer(event.getPlayer()).openInventory(inventory);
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
        Map<String, Integer> progress = progressService.getProgress(player, quest.getName());

        if (progress.isEmpty()) {
            progress = Collections.emptyMap();
        }

        for (Objective o : quest.getObjectives()) {
            int current = progress.getOrDefault(o.getTitle(), 0);
            components.add(Component.text(
                    "- Title: " + o.getTitle(), color));
            components.add(Component.text(
                    "  Target: " + o.getTarget(), color));
            components.add(Component.text(
                    "  Progress: " + current + "/" + o.getAmount(), color));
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

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}