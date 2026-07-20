package de.htwsaar.stl.questplugin.service.status;

import java.util.Set;
import java.util.UUID;

public interface QuestStatusService {

    QuestStatus getQuestStatus(UUID player, String quest);

    Set<String> getQuestsWithStatus(UUID player, QuestStatus questStatus);

    void updateStatus(UUID player, String questName, QuestStatus questStatus);

    void empty();

}