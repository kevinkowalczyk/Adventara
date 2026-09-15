package de.htwsaar.stl.questplugin.campaign;

import de.htwsaar.stl.questplugin.quest.model.Quest;

import java.util.List;

public interface CampaignRepository {

    List<Quest> getQuestsByCampaignId(String id);



}