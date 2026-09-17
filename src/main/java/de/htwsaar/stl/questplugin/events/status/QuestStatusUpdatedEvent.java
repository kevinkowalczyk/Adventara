package de.htwsaar.stl.questplugin.events.status;

import de.htwsaar.stl.questplugin.events.PlayerEvent;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class QuestStatusUpdatedEvent implements PlayerEvent {

    private final UUID player;
    private final String questName;
    private final QuestStatus newStatus;

}
