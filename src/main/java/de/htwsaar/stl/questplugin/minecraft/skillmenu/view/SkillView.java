package de.htwsaar.stl.questplugin.minecraft.skillmenu.view;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;

public record SkillView(SkillType skillType,
                        int level,
                        int experience,
                        int experienceForNextLevel) {
}
