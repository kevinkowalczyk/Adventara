package de.htwsaar.stl.adventara.achievement;

import de.htwsaar.stl.adventara.testsupport.TestQuestSourceCatalog;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import java.util.Set;

/** Explicit platform sources used by achievement definition tests without Bukkit. */
public final class AchievementSourceFixtures {
    private AchievementSourceFixtures() {
    }

    public static TestQuestSourceCatalog catalog() {
        return new TestQuestSourceCatalog(
                Set.of(BlockKey.minecraft("oak_log"), BlockKey.minecraft("stone"),
                        BlockKey.minecraft("glass")),
                Set.of(EnemyKey.minecraft("zombie"), EnemyKey.minecraft("skeleton")));
    }
}
