package io.github.kevinkowalczyk.adventara.skills.domain.events;

import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class AbilityUpgradeEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final AbilityType ability;
    private final AbilityValue before;
    private final AbilityValue after;

    @Override
    public String debugDescription() {
        return "ability=%s, value=%s -> %s".formatted(ability, before, after);
    }
}
