package io.github.kevinkowalczyk.adventara.skills.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.gameplay.application.port.outbound.ActionExperiencePort;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.EnemySkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Awards the configured skill experience for gameplay actions. */
@Component
@RequiredArgsConstructor
public class SkillActionExperienceAdapter implements ActionExperiencePort {

    private final BlockSkillRewardQuery blockRewards;
    private final EnemySkillRewardQuery enemyRewards;
    private final SkillExperienceRecorder skills;

    @Override
    public void awardForBlockBreak(UUID player, BlockSource source) {
        blockRewards.resolve(source).ifPresent(reward ->
                skills.addExperience(player, reward.xp(), reward.skillType(), XpSource.BLOCK_BREAK));
    }

    @Override
    public void awardForEntityKill(UUID player, EnemyKey source) {
        enemyRewards.resolve(source).ifPresent(reward ->
                skills.addExperience(player, reward.xp(), reward.skillType(), XpSource.ENTITY_KILL));
    }
}
