package de.htwsaar.stl.questplugin.events.abilities;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class AbilityUpgradeEvent {
    private final UUID player;
    private final AbilityType ability;
    private final AbilityValue before;
    private final AbilityValue after;
}