package de.htwsaar.stl.adventara.skills.bukkit.adapter.reward;

import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.skills.application.port.EnemySkillRewardResolver;
import de.htwsaar.stl.adventara.skills.application.reward.VanillaEnemySkillRewards;
import de.htwsaar.stl.adventara.skills.domain.model.SkillExperienceReward;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Supplies vanilla skill classification to the Bukkit action-processing adapters. */
@Component
public class BukkitEnemySkillRewardResolver implements EnemySkillRewardResolver {

    private final VanillaEnemySkillRewards rewards = new VanillaEnemySkillRewards();

    @Override
    public Optional<SkillExperienceReward> resolve(EnemyKey source) {
        return rewards.resolve(source);
    }
}
