package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import java.util.Optional;

/** Resolves skill rewards from immutable enemy observations, independently of quest targets. */
public interface EnemySkillRewardQuery {

    /**
     * Resolves the unscaled reward without world access, scheduling or experience assignment.
     * Repeated calls have no side effects and need no additional scheduler context.
     *
     * @param source the non-null enemy observation captured during the original event
     * @return the reward, or empty for unknown sources and sources without a skill reward
     * @throws NullPointerException if source is null
     */
    Optional<SkillExperienceReward> resolve(EnemyKey source);
}
