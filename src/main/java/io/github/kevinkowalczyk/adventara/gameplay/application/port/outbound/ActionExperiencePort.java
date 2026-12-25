package io.github.kevinkowalczyk.adventara.gameplay.application.port.outbound;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import java.util.UUID;

/**
 * Awards experience for a recorded gameplay action. Which actions are worth experience is the
 * implementation's decision; an action without a reward does nothing. Calls run synchronously in the
 * caller's context.
 */
public interface ActionExperiencePort {

    /** Awards the experience of one eligible block action, at most once per call. */
    void awardForBlockBreak(UUID player, BlockSource source);

    /** Awards the experience of one attributed kill, at most once per call. */
    void awardForEntityKill(UUID player, EnemyKey source);
}
