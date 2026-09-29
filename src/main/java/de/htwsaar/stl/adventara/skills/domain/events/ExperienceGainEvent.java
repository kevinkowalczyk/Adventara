package de.htwsaar.stl.adventara.skills.domain.events;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import de.htwsaar.stl.adventara.skills.domain.model.LevelUpResult;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;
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
