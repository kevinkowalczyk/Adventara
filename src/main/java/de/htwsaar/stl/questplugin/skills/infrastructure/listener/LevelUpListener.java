package de.htwsaar.stl.questplugin.skills.infrastructure.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LevelUpListener {

    private final EventBus eventBus;
    private final QuestLifecycleService questLifecycleService;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onLevelUp(LevelUpEvent event) {
        questLifecycleService.unlockQuests(event.getPlayer());
    }
}