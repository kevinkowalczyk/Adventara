package de.htwsaar.stl.questplugin.events;

import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.progress.model.QuestProgressTracker;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class QuestResponse {

    private final UUID player;
    private final Map<String, Quest> quests;
    private final Map<String, QuestStatus> questStatuses;
    private final Map<String, QuestProgressTracker> questProgress;

}