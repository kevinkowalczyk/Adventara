package de.htwsaar.stl.adventara.skills.application.port.inbound;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.NavigableMap;
import java.util.Set;

/** Read access to the configured ability catalogue, independent of any player. */
public interface AbilityCatalogQuery {
    /**
     * @param skill skill whose abilities are listed
     * @return immutable ability identities configured for the skill, empty when none
     */
    Set<AbilityType> abilityTypesFor(SkillType skill);

    /**
     * @param skill skill the ability belongs to
     * @param ability ability whose thresholds are listed
     * @return immutable level thresholds in ascending order, empty when not configured
     */
    NavigableMap<Integer, AbilityValue> levelsFor(SkillType skill, AbilityType ability);
}
