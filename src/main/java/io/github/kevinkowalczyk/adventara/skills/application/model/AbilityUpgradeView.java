package io.github.kevinkowalczyk.adventara.skills.application.model;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;

/** Values on either side of one configured threshold; before is null on first unlock. */
public record AbilityUpgradeView(AbilityType abilityType, AbilityValue before, AbilityValue after) { }
