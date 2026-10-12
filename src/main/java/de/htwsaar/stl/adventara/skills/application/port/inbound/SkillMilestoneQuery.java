package de.htwsaar.stl.adventara.skills.application.port.inbound;

import de.htwsaar.stl.adventara.skills.application.model.AbilityUpgradeView;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.NavigableMap;

/** Immutable thresholds that change at least one ability of a skill. */
public interface SkillMilestoneQuery {
    NavigableMap<Integer, List<AbilityUpgradeView>> milestonesOf(SkillType skill);
}
