package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;

/** Read-only quest definition and player status used by campaign views. */
public record CampaignQuestView(Quest quest, QuestStatus status) {
}
