package de.htwsaar.stl.questplugin.events.abilities;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.LevelUpResult;
import de.htwsaar.stl.questplugin.ability.model.XpSource;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class ExperienceGainEvent {
    private final UUID player;
    private final int amount;
    private final AbilityType abilityType;
    private final XpSource source;
    private final LevelUpResult levelUpResult;
}
