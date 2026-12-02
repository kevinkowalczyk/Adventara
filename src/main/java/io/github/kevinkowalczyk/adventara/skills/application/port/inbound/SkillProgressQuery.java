package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.UUID;

/** Progress values for menus and commands, including the experience needed for the next level. */
public interface SkillProgressQuery {
    /**
     * @param player player whose skills are read
     * @return one entry per {@code SkillType} in enum order; skills that are not loaded appear as
     *         a new skill at level one without experience
     */
    List<SkillProgress> progressOf(UUID player);

    /**
     * @param player player whose skill is read
     * @param skill skill to read
     * @return the cached skill, or a new skill at level one without experience
     */
    SkillProgress progressOf(UUID player, SkillType skill);

    /**
     * @param player player whose skills are read
     * @return only the cached skills in {@code SkillType} order; empty when nothing is loaded
     */
    List<SkillProgress> loadedProgressOf(UUID player);
}
