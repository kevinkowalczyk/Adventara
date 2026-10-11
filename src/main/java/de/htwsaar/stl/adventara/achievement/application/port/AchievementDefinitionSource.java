package de.htwsaar.stl.adventara.achievement.application.port;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementDefinitionLookup;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Validated, immutable achievement catalogue with the indexes needed to find affected IDs. */
public interface AchievementDefinitionSource extends AchievementDefinitionLookup {
    /**
     * @param key measured source and target
     * @return IDs of definitions measured by the key, including aggregate definitions when the
     *         key supports aggregation
     */
    List<String> forRequirement(AchievementProgressKey key);

    /** @return all configured achievement IDs in display order */
    Set<String> getIds();

    /** @return all configured definitions in display order */
    Collection<Achievement> getAllAchievements();
}
