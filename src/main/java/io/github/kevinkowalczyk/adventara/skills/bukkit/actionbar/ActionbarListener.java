package io.github.kevinkowalczyk.adventara.skills.bukkit.actionbar;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.domain.events.AbilityActivatedEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ActionbarListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final ActionbarTracker tracker;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onAbilityActivated(AbilityActivatedEvent event) {
        tracker.displayActionbar(
                event.getPlayerId(),
                event.getAbilityType(),
                (int) event.getDuration().toSeconds()
        );
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
