package de.htwsaar.stl.adventara.quest.domain.events.progress;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.progress.mapping.EntityKillMapping;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class EntityKillEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final Optional<QuestTargetType> targetType;
    private final Optional<EntityKillMapping.AbilityGain> abilityGain;
    private final WorldPosition position;

    @Override
    public String debugDescription() {
        return "target=%s, abilitygain=%s".formatted(targetType.orElse(null), abilityGain.orElse(null));
    }
}
