package de.htwsaar.stl.questplugin.events.progress;

import de.htwsaar.stl.questplugin.debug.DebuggableEvent;
import de.htwsaar.stl.questplugin.events.PlayerEvent;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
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
