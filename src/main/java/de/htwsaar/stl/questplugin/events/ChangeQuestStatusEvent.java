package de.htwsaar.stl.questplugin.events;

import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class ChangeQuestStatusEvent {
    private final UUID player;
    private final String questName;
    private final QuestStatus questStatus;
}
