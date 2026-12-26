package io.github.kevinkowalczyk.adventara.quest.rewards.application.service;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaim;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantEntry;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardClaimQuery;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardClaimUseCase;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardGrantUseCase;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Hands out the reward claims of a player's {@link QuestLog} and records each outcome there. A claim is
 * marked as in delivery before anything is handed out, so a delivery that was cut off is not repeated.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RewardClaimService implements RewardClaimUseCase, RewardClaimQuery {

    private final QuestLogRepository questLogs;
    private final RewardGrantUseCase rewards;

    @Override
    public void deliverOpenClaims(UUID player) {
        questLogs.find(player).ifPresent(questLog -> questLog.rewardClaims().forEach(claim -> {
            // Refused for claims that are not open, including one delivered by a nested call.
            if (questLog.beginDelivery(claim.id())) {
                questLogs.changed(questLog);
                deliver(questLog, claim);
                questLogs.changed(questLog);
            }
        }));
    }

    @Override
    public boolean hasUndeliveredRewards(UUID player, QuestId questId) {
        return questLogs.find(player).stream()
                .flatMap(questLog -> questLog.rewardClaims().stream())
                .anyMatch(claim -> claim.questId().equals(questId));
    }

    private void deliver(QuestLog questLog, RewardClaim claim) {
        RewardGrantEntry entry;
        try {
            entry = rewards.grantRewards(questLog.player(), List.of(claim.reward())).entries().getFirst();
        } catch (RuntimeException failure) {
            questLog.markUncertain(claim.id());
            log.error("Reward delivery threw for player {}, quest {}, claim {} ({} x{}); the player may "
                            + "already have it, so it is not repeated",
                    questLog.player(), claim.questId(), claim.id(), claim.reward().name(),
                    claim.reward().amount(), failure);
            return;
        }
        settle(questLog, claim, entry);
    }

    /** The gold-nugget fallback replaces the money, so its outcome decides when it was attempted. */
    private void settle(QuestLog questLog, RewardClaim claim, RewardGrantEntry entry) {
        RewardDeliveryResult result = entry.fallback().orElse(entry.result());
        switch (result.status()) {
            case SUCCESS -> {
                questLog.delivered(claim.id());
                if (entry.fallback().isPresent()) {
                    log.warn("Player {} received gold nuggets instead of money for quest {} (x{}): {}",
                            questLog.player(), claim.questId(), claim.reward().amount(), entry.result().detail());
                }
            }
            case PLAYER_UNAVAILABLE, ECONOMY_UNAVAILABLE, REJECTED -> {
                questLog.reopen(claim.id());
                log.warn("Reward not delivered to player {}, quest {}, claim {} ({} x{}): {} ({}); "
                                + "it is attempted again at the next login",
                        questLog.player(), claim.questId(), claim.id(), claim.reward().name(),
                        claim.reward().amount(), result.status(), result.detail());
            }
            case UNCERTAIN -> {
                questLog.markUncertain(claim.id());
                log.error("Reward delivery unclear for player {}, quest {}, claim {} ({} x{}): {} ({}); "
                                + "the player may already have it, so it is not repeated",
                        questLog.player(), claim.questId(), claim.id(), claim.reward().name(),
                        claim.reward().amount(), result.status(), result.detail());
            }
        }
    }
}
