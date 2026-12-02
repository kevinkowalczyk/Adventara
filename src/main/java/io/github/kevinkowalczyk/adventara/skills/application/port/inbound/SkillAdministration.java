package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.UUID;

/** Administrative skill changes issued by operators. */
public interface SkillAdministration {
    /**
     * Sets a skill level without touching its experience. A level-up event is published only
     * when the level increases; no ability upgrade events are published.
     *
     * @param player player whose skill changes
     * @param skillType skill to change; created at level one when absent
     * @param level new level
     */
    void setLevel(UUID player, SkillType skillType, int level);
}
