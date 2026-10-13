package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryResult;
import de.htwsaar.stl.adventara.quest.rewards.application.port.InventoryRewardPort;
import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItem;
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
