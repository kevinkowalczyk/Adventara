package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import java.util.UUID;

/**
 * Arranges and reads quest statuses directly through a {@link QuestLogRepository}. {@link #put}
 * overrides the status and discards the recorded event, as a test setup should.
 */
public final class QuestStatusSetup {

    private QuestStatusSetup() {
    }

    public static void put(QuestLogRepository logs, UUID player, QuestId questId, QuestStatus status) {
        var log = logs.of(player);
        log.overrideStatus(questId, status);
        log.pullEvents();
    }

    public static Optional<QuestStatus> get(QuestLogRepository logs, UUID player, QuestId questId) {
        return logs.find(player).flatMap(log -> log.statusOf(questId));
    }
}
