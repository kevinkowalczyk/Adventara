package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Returns a fixed skill reward while recording the neutral source snapshot seen by the adapter. */
public final class FixedBlockSkillRewardQuery implements BlockSkillRewardQuery {
    private final Optional<SkillExperienceReward> reward;
    private final List<BlockSource> sources = new ArrayList<>();

    public FixedBlockSkillRewardQuery(SkillExperienceReward reward) {
        this.reward = Optional.ofNullable(reward);
    }

    @Override
    public Optional<SkillExperienceReward> resolve(BlockSource source) {
        sources.add(source);
        return reward;
    }

    public List<BlockSource> sources() {
        return List.copyOf(sources);
    }
}
