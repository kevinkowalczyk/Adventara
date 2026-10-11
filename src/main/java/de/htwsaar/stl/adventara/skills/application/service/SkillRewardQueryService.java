package de.htwsaar.stl.adventara.skills.application.service;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import de.htwsaar.stl.adventara.skills.application.port.inbound.EnemySkillRewardQuery;
import de.htwsaar.stl.adventara.skills.domain.model.SkillExperienceReward;
import de.htwsaar.stl.adventara.skills.domain.reward.VanillaBlockSkillRewards;
import de.htwsaar.stl.adventara.skills.domain.reward.VanillaEnemySkillRewards;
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
