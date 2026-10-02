package de.htwsaar.stl.adventara.skills.bukkit.actionbar;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.skills.domain.events.AbilityActivatedEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ActionbarListener {

    private final ActionbarTracker tracker;
    private final EventBus eventBus;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @PreDestroy
    private void teardown() {
        eventBus.unregister(this);
    }

    @Subscribe
    public void onAbilityActivated(AbilityActivatedEvent event) {
        tracker.displayActionbar(
                event.getPlayerId(),
                event.getAbilityType(),
                (int) event.getDuration().toSeconds()
        );
    }
}
