package io.github.kevinkowalczyk.adventara.skills.domain.events;

import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class LevelUpEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    private final SkillType skillType;
    private final int oldLevel;
    private final int newLevel;

    @Override
    public String debugDescription() {
        return "skill=%s, level=%d -> %d".formatted(skillType, oldLevel, newLevel);
    }
}
