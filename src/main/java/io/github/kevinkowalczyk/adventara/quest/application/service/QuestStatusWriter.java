package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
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

    private final QuestLogRepository logs;
    private final DomainEventPublisher eventPublisher;

    public QuestStatusWriter(QuestLogRepository logs, DomainEventPublisher eventPublisher) {
        this.logs = logs;
        this.eventPublisher = eventPublisher;
    }

    /** Overrides the status in the player's log and publishes the recorded status update. */
    public void write(UUID player, QuestId questId, QuestStatus status) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(status, "status");

        QuestLog log = logs.of(player);
        log.overrideStatus(questId, status);
        logs.changed(log);
        log.pullEvents().forEach(eventPublisher::publish);
    }
}
