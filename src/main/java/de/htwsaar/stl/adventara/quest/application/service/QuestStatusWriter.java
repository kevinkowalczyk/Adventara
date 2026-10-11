package de.htwsaar.stl.adventara.quest.application.service;

import de.htwsaar.stl.adventara.quest.application.port.QuestStatusStore;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Single write path for status changes that other features may observe. Only quest use cases
 * write statuses; other features read them through {@code QuestStatusQuery}.
 */
@Component
public class QuestStatusWriter {

    private final QuestStatusStore store;
    private final DomainEventPublisher eventPublisher;

    public QuestStatusWriter(QuestStatusStore store, DomainEventPublisher eventPublisher) {
        this.store = store;
        this.eventPublisher = eventPublisher;
    }

    /** Caches the new status and publishes {@link QuestStatusUpdatedEvent}. */
    public void write(UUID player, String questKey, QuestStatus status) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(questKey, "questKey");
        Objects.requireNonNull(status, "status");

        store.put(player, questKey, status);
        eventPublisher.publish(new QuestStatusUpdatedEvent(player, questKey, status));
    }
}
