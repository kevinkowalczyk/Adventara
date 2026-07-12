package de.htwsaar.stl.questplugin.events;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class SendAllQuestsEvent {

    private final UUID player;
    private final Map<String, Quest> quests;
    private final Map<String, QuestStatus> questStatuses;

}