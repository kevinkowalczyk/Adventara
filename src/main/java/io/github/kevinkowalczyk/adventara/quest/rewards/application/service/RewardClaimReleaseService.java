package io.github.kevinkowalczyk.adventara.quest.rewards.application.service;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardClaimReleaseUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Separate from {@link RewardClaimService}, because the player-data lifecycle calls it and that service calls the lifecycle. */
@Service
@RequiredArgsConstructor
public class RewardClaimReleaseService implements RewardClaimReleaseUseCase {

    private final QuestLogRepository questLogs;

    @Override
    public void releaseWaitingClaims(UUID player) {
        questLogs.find(player).ifPresent(this::release);
    }

    @Override
    public void releaseAllWaitingClaims() {
        questLogs.loaded().forEach(this::release);
    }

    private void release(QuestLog questLog) {
        if (questLog.reopenWaiting()) {
            questLogs.changed(questLog);
        }
    }
}
