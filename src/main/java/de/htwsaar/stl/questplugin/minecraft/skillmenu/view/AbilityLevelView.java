package de.htwsaar.stl.questplugin.minecraft.skillmenu.view;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValueFormat;

public record AbilityLevelView(int level,
                               AbilityValue value,
                               boolean completed,
                               boolean upgraded,
                               AbilityValueFormat valueFormat) {
}