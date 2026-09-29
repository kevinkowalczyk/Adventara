package de.htwsaar.stl.adventara.quest.domain.events.progress;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.progress.mapping.BlockBreakMapping;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class BlockBrokenEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final Optional<QuestTargetType> targetType;
    private final Optional<BlockBreakMapping.AbilityGain> abilityGain;

    @Override
    public String debugDescription() {
        return "target=%s, abilitygain=%s"
                .formatted(targetType.orElse(null), abilityGain.orElse(null));
    }
}
