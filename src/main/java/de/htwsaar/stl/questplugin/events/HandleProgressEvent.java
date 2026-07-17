package de.htwsaar.stl.questplugin.events;

import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class HandleProgressEvent {
    private final UUID player;
    private final QuestTargetType targetType;
}
