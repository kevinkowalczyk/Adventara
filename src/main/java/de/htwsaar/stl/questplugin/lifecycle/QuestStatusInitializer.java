package de.htwsaar.stl.questplugin.lifecycle;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class QuestStatusInitializer {

    private final QuestStatusService statusService;
    private final QuestService questService;
    private final QuestStatusCache statusCache;
    private final EventBus eventBus;
    private final QuestLifecycleService questLifecycleService;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @PreDestroy
    private void destroy() {
        eventBus.unregister(this);
    }

    @Subscribe
    public void onPlayerJoined(PlayerJoinedEvent event) {
        UUID player = event.getPlayer();

        statusService.loadPlayer(player);

        Set<String> existing = statusCache.getAll(player)
                        .keySet();

        List<Quest> missing = questService.getAllQuests()
                .values()
                .stream()
                .filter(q -> !existing.contains(q.getName()))
                .toList();

        if (!missing.isEmpty()) {
            statusService.addMissingQuests(player, missing);
        }

        questLifecycleService.unlockQuests(player);
    }
}