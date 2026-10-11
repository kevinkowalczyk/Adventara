package de.htwsaar.stl.adventara.skills.domain.progression;

import de.htwsaar.stl.adventara.skills.domain.model.SkillType;

import java.util.UUID;

/**
 * Service responsible for managing player skill progression.
 *
 * <p>Transitional read access to skill levels; the other skill use cases live behind the
 * application ports.</p>
 *
 * <p>Experience gains are processed according to the applicable experience
 * multiplier and may result in experience gain and level-up events being
 * published.</p>
 */
public interface SkillProgressionService {

    /**
     * Returns the current level of the specified skill for a player.
     *
     * <p>If the player does not have the specified skill yet, the skill is
     * treated as newly created and its initial level is returned.</p>
     *
     * @param player the UUID of the player whose skill level should be retrieved
     * @param skillType the type of skill whose level should be retrieved
     * @return the current level of the skill
     */
    int getLevel(UUID player, SkillType skillType);
}
