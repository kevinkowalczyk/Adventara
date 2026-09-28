package de.htwsaar.stl.adventara.delivery.infrastructure.service;

import de.htwsaar.stl.adventara.delivery.domain.DeliveryResult;

import java.util.UUID;

public interface QuestDeliveryService {

    DeliveryResult deliver(
            UUID player,
            String npcId,
            String questKey,
            String objectiveKey
    );

}
