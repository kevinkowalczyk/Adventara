package de.htwsaar.stl.questplugin.delivery.infrastructure.service;

import de.htwsaar.stl.questplugin.delivery.domain.DeliveryResult;

import java.util.UUID;

public interface QuestDeliveryService {

    DeliveryResult deliver(
            UUID player,
            String npcId,
            String questKey,
            String objectiveKey
    );

}
