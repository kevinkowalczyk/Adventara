package de.htwsaar.stl.adventara.skills.bukkit.adapter.reward;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.skills.application.port.BlockSkillRewardResolver;
import de.htwsaar.stl.adventara.skills.application.reward.VanillaBlockSkillRewards;
import de.htwsaar.stl.adventara.skills.domain.model.SkillExperienceReward;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Supplies vanilla skill classification to the Bukkit action-processing adapters. */
@Component
public class BukkitBlockSkillRewardResolver implements BlockSkillRewardResolver {

    private final VanillaBlockSkillRewards rewards = new VanillaBlockSkillRewards();

    @Override
    public Optional<SkillExperienceReward> resolve(BlockSource source) {
        return rewards.resolve(source);
    }
}
