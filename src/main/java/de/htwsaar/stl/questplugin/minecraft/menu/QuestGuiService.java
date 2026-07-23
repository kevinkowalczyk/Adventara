package de.htwsaar.stl.questplugin.minecraft.menu;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.QuestRequest;
import de.htwsaar.stl.questplugin.events.QuestResponse;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestGuiService {

    private final EventBus eventBus;
    private final QuestStatusCache statusCache;
    private final QuestService questService;
    private final QuestProgressService progressService;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void sendQuestResponse(QuestRequest questRequest) {
        UUID player = questRequest.getPlayer();

        System.out.println("DEBUG IN QuestGuiService.sendQuestResponse()");
        System.out.println("Output" + progressService.getQuestProgress(player));

        eventBus.post(new QuestResponse(
                player,
                questService.getAllQuests(),
                statusCache.getAll(player),
                progressService.getQuestProgress(player)
                )
        );
    }
}