package de.htwsaar.stl.questplugin.events.abilities;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.model.LevelUpResult;
import de.htwsaar.stl.questplugin.skills.domain.model.XpSource;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class ExperienceGainEvent {
    private final UUID player;
    private final int amount;
    private final SkillType skillType;
    private final XpSource source;
    private final LevelUpResult result;
}