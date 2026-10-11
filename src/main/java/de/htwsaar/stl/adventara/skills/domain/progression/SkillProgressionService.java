package de.htwsaar.stl.adventara.skills.domain.progression;

import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;

import java.util.List;
import java.util.UUID;

/**
 * Service responsible for managing player skill progression.
 *
 * <p>Transitional read access to skill levels and the cached skills of a player; experience
 * awards and administrative changes live behind the application ports.</p>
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

    /**
     * Returns all skills currently available for the given player.
     *
     * <p>Only skills that are currently present in the player's cache are
     * returned. Skills that have not yet been created or loaded are not
     * included in the result.</p>
     *
     * @param player the UUID of the player whose skills should be retrieved
     * @return a list containing all currently available skills of the player
     */
    List<Skill> getSkills(UUID player);
}
