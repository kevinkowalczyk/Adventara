package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataSaveUseCase;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardDeliveryDispatcher;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Saves through the player-data lifecycle and dispatches the delivery with the platform scheduler. */
@Component
@RequiredArgsConstructor
@Slf4j
public class SavingRewardDeliveryDispatcher implements RewardDeliveryDispatcher {

    private final PlayerDataSaveUseCase playerData;
    private final PlatformTaskScheduler taskScheduler;

    @Override
    public void saveThenDeliver(UUID player, Runnable delivery, Runnable notStarted) {
        playerData.save(player).whenComplete((saved, failure) -> {
            if (failure != null) {
                log.error("Could not save player {} before delivering rewards", player, failure);
            }
            boolean stored = failure == null && saved;
            if (!stored || !dispatch(player, delivery)) {
                notStarted.run();
            }
        });
    }

    private boolean dispatch(UUID player, Runnable delivery) {
        try {
            return taskScheduler.executeForPlayer(player, delivery);
        } catch (RuntimeException exception) {
            log.warn("Could not schedule the reward delivery of player {}", player, exception);
            return false;
        }
    }
}
