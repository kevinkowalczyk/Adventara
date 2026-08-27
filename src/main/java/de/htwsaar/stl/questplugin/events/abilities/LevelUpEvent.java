package de.htwsaar.stl.questplugin.events.abilities;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class LevelUpEvent {
    private final UUID player;
    private final SkillType skillType;
    private final int oldLevel;
    private final int newLevel;
}