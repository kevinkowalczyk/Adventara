package io.github.kevinkowalczyk.adventara.skills.domain.events;

import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.model.LevelUpResult;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class ExperienceGainEvent implements PlayerEvent, DebuggableEvent {
    private final UUID player;
    /** Awarded experience in hundredths of an XP, after applying the multiplier. */
    private final long scaledAmount;
    private final SkillType skillType;
    private final XpSource source;
    private final LevelUpResult result;

    @Override
    public String debugDescription() {
        return "skill=%s, scaledAmount=%d, source=%s".formatted(skillType, scaledAmount, source);
    }
}
