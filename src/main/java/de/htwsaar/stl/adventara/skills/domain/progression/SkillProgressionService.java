package de.htwsaar.stl.adventara.skills.domain.progression;

import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;

import java.util.List;
import java.util.UUID;

/**
 * Service responsible for managing player skill progression.
 *
 * <p>Provides functionality for adding experience to skills, retrieving
 * skill levels and accessing the skills currently available for a player.</p>
 *
 * <p>Experience gains are processed according to the applicable experience
 * multiplier and may result in experience gain and level-up events being
 * published.</p>
 */
public interface SkillProgressionService {

    /**
     * Adds experience to the specified skill of a player.
     *
     * <p>The actual amount of experience gained may be modified by the
     * applicable experience multiplier for the player's current skill level.
     * If the player does not have the specified skill yet, the skill is
     * created automatically.</p>
     *
     * <p>An experience gain event is published after the experience has been
     * applied. If the experience gain results in one or more level-ups,
     * a corresponding level-up event is published as well.</p>
     *
     * @param player the UUID of the player receiving the experience
     * @param amount the base amount in whole XP; the service converts it to stored units
     * @param skillType the type of skill receiving the experience
     * @param source the source of the experience gain
     */
    void addExperience(UUID player, long amount, SkillType skillType, XpSource source);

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
