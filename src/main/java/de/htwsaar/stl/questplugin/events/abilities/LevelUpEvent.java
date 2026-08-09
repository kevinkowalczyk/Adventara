package de.htwsaar.stl.questplugin.events.abilities;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class LevelUpEvent {
    private final UUID player;
    private final AbilityType abilityType;
    private final int oldLevel;
    private final int newLevel;
}
