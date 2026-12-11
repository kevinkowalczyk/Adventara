package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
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
    public void write(UUID player, QuestId questId, QuestStatus status) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(status, "status");

        store.put(player, questId, status);
        eventPublisher.publish(new QuestStatusUpdatedEvent(player, questId, status));
    }
}
