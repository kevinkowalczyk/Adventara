package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerSessionEndParticipant;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardClaimReleaseUseCase;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Reopens rewards that were not handed out before the session ended, so the final save stores them as open. */
@Component
@RequiredArgsConstructor
public class RewardClaimSessionEndParticipantAdapter implements PlayerSessionEndParticipant {

    private final RewardClaimReleaseUseCase rewardClaims;

    @Override
    public CompletionStage<Void> beforeLogoutSave(UUID player, long generation) {
        rewardClaims.releaseWaitingClaims(player);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletionStage<Void> beforeShutdownSave() {
        rewardClaims.releaseAllWaitingClaims();
        return CompletableFuture.completedFuture(null);
    }
}
