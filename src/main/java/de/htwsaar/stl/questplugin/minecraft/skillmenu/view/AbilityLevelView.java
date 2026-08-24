package de.htwsaar.stl.questplugin.minecraft.skillmenu.view;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;

public record AbilityLevelView(int level,
                               AbilityValue value,
                               boolean completed
                               ) {
}