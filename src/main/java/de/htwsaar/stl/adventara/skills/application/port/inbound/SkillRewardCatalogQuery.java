package de.htwsaar.stl.adventara.skills.application.port.inbound;

import de.htwsaar.stl.adventara.skills.application.model.SkillRewardSource;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.List;

/** Read-only vanilla sources ordered by XP descending, then display name. */
public interface SkillRewardCatalogQuery {
    /** @param level skill level whose XP multiplier scales the shown experience */
    List<SkillRewardSource> topSources(SkillType skill, int level, int limit);
}
