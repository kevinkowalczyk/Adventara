package de.htwsaar.stl.adventara.skills.application.port;

import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.Optional;
import java.util.UUID;

/** Read access to the skills of loaded players. Calls are synchronous and in-memory. */
public interface SkillStore {
    /**
     * @param player owner of the skill
     * @param skillType skill to look up
     * @return the cached skill, or empty when the player or skill is not cached
     */
    Optional<Skill> getSkill(UUID player, SkillType skillType);
}
