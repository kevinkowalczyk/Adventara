package de.htwsaar.stl.questplugin.events.progress;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class EntityKillEvent {
    private final UUID player;
    private final QuestTargetType targetType;
    private final AbilityType abilityType;
    private final Integer xp;
}
