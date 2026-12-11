package io.github.kevinkowalczyk.adventara.notification.application.service;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.GuidanceNotificationOutput;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.ReadyQuestWelcome;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Selects a ready-quest welcome summary without accessing Minecraft players. */
@Service
@RequiredArgsConstructor
public class ReadyQuestWelcomeService implements ReadyQuestWelcome {

    private final PlayerDataReadinessQuery readinessQuery;
    private final QuestStatusQuery statusQuery;
    private final GuidanceNotificationOutput output;

    @Override
    public void welcome(UUID playerId, long generation) {
        Objects.requireNonNull(playerId, "playerId");
        if (!isReady(playerId, generation)) {
            return;
        }
        int count = statusQuery.keysWithStatus(playerId, QuestStatus.READY).size();
        if (count > 0 && isReady(playerId, generation)) {
            output.enqueue(playerId, new Notification.ReadyQuestsWelcome(count));
        }
    }

    /** Prevents an obsolete or unsuccessful login from announcing cached rewards. */
    private boolean isReady(UUID playerId, long generation) {
        PlayerDataReadiness readiness = readinessQuery.getReadiness(playerId);
        return readiness.state() == PlayerDataReadinessState.READY
                && readiness.generation() == generation;
    }
}
