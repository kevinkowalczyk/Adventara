package de.htwsaar.stl.adventara.quest.domain.service;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;

import java.util.List;

public interface NpcQuestIndex {

    List<Quest> getEligibleOffers(String npcId);

    List<Quest> getDeliveryQuests(String npcId);

}
