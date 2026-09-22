package de.htwsaar.stl.questplugin.quest.service;

import de.htwsaar.stl.questplugin.quest.model.Quest;

import java.util.List;

public interface NpcQuestIndex {

    List<Quest> getEligibleOffers(String npcId);

    List<Quest> getDeliveryQuests(String npcId);

}
