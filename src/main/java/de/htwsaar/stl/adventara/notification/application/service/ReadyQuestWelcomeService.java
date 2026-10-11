package de.htwsaar.stl.adventara.notification.application.service;

import de.htwsaar.stl.adventara.notification.application.model.Notification;
import de.htwsaar.stl.adventara.notification.application.port.GuidanceNotificationOutput;
import de.htwsaar.stl.adventara.notification.application.port.inbound.ReadyQuestWelcome;
import de.htwsaar.stl.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadiness;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadinessState;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Selects a ready-quest welcome summary without accessing Minecraft players. */
@Service
@RequiredArgsConstructor
public class ReadyQuestWelcomeService implements ReadyQuestWelcome {

    private final PlayerDataReadinessQuery readinessQuery;
    private final QuestStatusService statusService;
    private final GuidanceNotificationOutput output;

    @Override
    public void welcome(UUID playerId, long generation) {
        Objects.requireNonNull(playerId, "playerId");
        if (!isReady(playerId, generation)) {
            return;
        }
        int count = statusService.getQuestsWithStatus(playerId, QuestStatus.READY).size();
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
