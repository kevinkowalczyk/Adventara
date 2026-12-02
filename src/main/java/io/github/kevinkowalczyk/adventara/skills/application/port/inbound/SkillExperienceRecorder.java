package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import java.util.UUID;

/** Receives experience awards from gameplay and quest rewards. */
public interface SkillExperienceRecorder {
    /**
     * Adds experience to a skill, creating the skill when the player has none yet.
     *
     * <p>The amount is scaled by the player's configured XP multiplier at the level held before
     * the award; multipliers below one are ignored. An experience gain event is published after
     * the award; a level-up publishes a level-up event followed by one upgrade event per improved
     * ability.
     *
     * @param player player receiving the experience
     * @param amount base amount in whole XP; converted to stored units by the service
     * @param skillType skill receiving the experience
     * @param source origin of the award
     */
    void addExperience(UUID player, long amount, SkillType skillType, XpSource source);
}
