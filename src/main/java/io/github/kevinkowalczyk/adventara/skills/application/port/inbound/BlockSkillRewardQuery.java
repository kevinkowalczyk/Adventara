package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import java.util.Optional;

/** Resolves skill rewards from immutable block observations, independently of quest targets. */
public interface BlockSkillRewardQuery {

    /**
     * Resolves the unscaled reward without world access, scheduling or experience assignment.
     * Repeated calls have no side effects and need no additional scheduler context.
     *
     * @param source the non-null block observation captured during the original event
     * @return the reward, or empty for unknown sources and sources without a skill reward
     * @throws NullPointerException if source is null
     */
    Optional<SkillExperienceReward> resolve(BlockSource source);
}
