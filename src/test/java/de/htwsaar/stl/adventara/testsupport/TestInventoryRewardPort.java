package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryResult;
import de.htwsaar.stl.adventara.quest.rewards.application.port.InventoryRewardPort;
import java.util.UUID;

/** Neutral inventory implementation for Spring integration tests without a Bukkit server. */
public class TestInventoryRewardPort implements InventoryRewardPort {

    @Override
    public RewardDeliveryResult checkPlayer(UUID playerId) {
        return RewardDeliveryResult.success();
    }

    @Override
    public RewardDeliveryResult grantItems(UUID playerId, RewardType type, int amount) {
        return RewardDeliveryResult.success();
    }
}
