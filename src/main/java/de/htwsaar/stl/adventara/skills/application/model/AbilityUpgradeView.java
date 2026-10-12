package de.htwsaar.stl.adventara.skills.application.model;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;

/** Values on either side of one configured threshold; before is null on first unlock. */
public record AbilityUpgradeView(AbilityType abilityType, AbilityValue before, AbilityValue after) { }
