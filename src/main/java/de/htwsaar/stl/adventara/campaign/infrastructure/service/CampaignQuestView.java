package de.htwsaar.stl.adventara.campaign.infrastructure.service;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;

/** Read-only quest definition and player status used by campaign views. */
public record CampaignQuestView(Quest quest, QuestStatus status) {
}
