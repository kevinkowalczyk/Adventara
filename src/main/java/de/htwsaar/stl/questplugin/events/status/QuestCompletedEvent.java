package de.htwsaar.stl.questplugin.events.status;

import de.htwsaar.stl.questplugin.quest.model.Quest;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class QuestCompletedEvent {

    private final UUID player;
    private final Quest quest;

}
