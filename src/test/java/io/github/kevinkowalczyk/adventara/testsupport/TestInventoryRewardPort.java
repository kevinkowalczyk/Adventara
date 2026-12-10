package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.InventoryRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.util.UUID;

/** Neutral inventory implementation for Spring integration tests without a Bukkit server. */
public class TestInventoryRewardPort implements InventoryRewardPort {

    @Override
    public RewardDeliveryResult checkPlayer(UUID playerId) {
        return RewardDeliveryResult.success();
    }

    @Override
    public RewardDeliveryResult grantItems(UUID playerId, RewardItem item, int amount) {
        return RewardDeliveryResult.success();
    }
}
