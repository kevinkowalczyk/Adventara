package de.htwsaar.stl.adventara.skills.bukkit.menu.view;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValueFormat;

public record AbilityLevelView(int level,
                               AbilityValue value,
                               boolean completed,
                               boolean upgraded,
                               AbilityValueFormat valueFormat) {
}