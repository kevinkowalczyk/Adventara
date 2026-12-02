package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.EnemySkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.reward.VanillaBlockSkillRewards;
import io.github.kevinkowalczyk.adventara.skills.domain.reward.VanillaEnemySkillRewards;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Serves the vanilla skill reward tables for blocks and enemies. */
@Service
public class SkillRewardQueryService implements BlockSkillRewardQuery, EnemySkillRewardQuery {
    private final VanillaBlockSkillRewards blocks = new VanillaBlockSkillRewards();
    private final VanillaEnemySkillRewards enemies = new VanillaEnemySkillRewards();

    @Override
    public Optional<SkillExperienceReward> resolve(BlockSource source) {
        return blocks.resolve(source);
    }

    @Override
    public Optional<SkillExperienceReward> resolve(EnemyKey source) {
        return enemies.resolve(source);
    }
}
