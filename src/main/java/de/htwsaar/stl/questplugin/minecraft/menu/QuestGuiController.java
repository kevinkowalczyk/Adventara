package de.htwsaar.stl.questplugin.minecraft.menu;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.QuestRequest;
import de.htwsaar.stl.questplugin.events.QuestResponse;
import de.htwsaar.stl.questplugin.events.RefreshQuestMenuEvent;
import de.htwsaar.stl.questplugin.events.status.QuestInteractionEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class QuestGuiController {

    private final EventBus eventBus;
    private final QuestGuiManager manager;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    public void openMenu(UUID player) {
        QuestGuiMenu menu = manager.getOrCreate(player);

        Bukkit.getPlayer(player)
                .openInventory(menu.getInventory());

        eventBus.post(new QuestRequest(player));
    }

    public void closeMenu(UUID player) {
        manager.close(player);
    }

    public void handleClick(UUID player, QuestGuiMenu menu, int slot) {

        System.out.println("Current Map: " + manager.get(player));

        String questName = menu.getQuestForSlot(slot);

        if (questName == null) {
            return;
        }

        eventBus.post(new QuestInteractionEvent(player, questName));
        eventBus.post(new RefreshQuestMenuEvent(player));
    }

    @Subscribe
    private void onRefresh(RefreshQuestMenuEvent event) {

        if (!manager.isOpen(event.getPlayer())) {
            return;
        }

        eventBus.post(new QuestRequest(event.getPlayer()));
    }

    @Subscribe
    private void receiveQuestResponse(QuestResponse response) {

        manager.get(response.getPlayer()).ifPresent(menu -> {

            menu.render(
                    response.getQuests(),
                    response.getQuestStatuses(),
                    response.getQuestProgress(),
                    response.getPlayer()
            );
        });
    }
}