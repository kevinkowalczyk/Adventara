package de.htwsaar.stl.adventara.skills.application.port.inbound;

import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.UUID;

/** Read-only access to the current skill levels of loaded players. */
public interface SkillLevelQuery {
    /**
     * @param player owner of the skill
     * @param skill skill to measure
     * @return the current ability level, or zero when the skill is not cached
     */
    int levelOf(UUID player, SkillType skill);
}
