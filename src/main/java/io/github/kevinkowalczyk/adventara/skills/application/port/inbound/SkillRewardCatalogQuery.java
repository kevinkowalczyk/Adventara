package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.skills.application.model.SkillRewardSource;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;

/** Read-only vanilla sources ordered by XP descending, then display name. */
public interface SkillRewardCatalogQuery {
    /** @param level skill level whose XP multiplier scales the shown experience */
    List<SkillRewardSource> topSources(SkillType skill, int level, int limit);
}
