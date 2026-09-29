package de.htwsaar.stl.adventara.skills.bukkit.menu.view;

import de.htwsaar.stl.adventara.skills.domain.model.SkillType;

public record SkillView(SkillType skillType,
                        int level,
                        long experience,
                        long experienceForNextLevel) {
}
