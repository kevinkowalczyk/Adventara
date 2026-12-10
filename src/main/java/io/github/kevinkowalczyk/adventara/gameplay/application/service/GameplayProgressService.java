package io.github.kevinkowalczyk.adventara.gameplay.application.service;

import io.github.kevinkowalczyk.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.EnemySkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Coordinates independent quest and skill outcomes synchronously in the caller's context. */
@Service
@Slf4j
@RequiredArgsConstructor
public class GameplayProgressService implements GameplayActionRecorder {

    private final DomainEventPublisher events;
    private final BlockSkillRewardQuery blockRewards;
    private final EnemySkillRewardQuery enemyRewards;
    private final SkillExperienceRecorder skills;

    @Override
    public void recordBlockBreak(UUID player, BlockSource source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(source, "source");
        var reward = blockRewards.resolve(source);
        events.publish(new BlockBrokenEvent(player, source));
        reward.ifPresent(value -> awardExperience(player, value, XpSource.BLOCK_BREAK));
    }

    @Override
    public void recordEntityKill(UUID player, EnemyKey source, WorldPosition position) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(position, "position");
        var reward = enemyRewards.resolve(source);
        events.publish(new EntityKillEvent(player, source, position));
        reward.ifPresent(value -> awardExperience(player, value, XpSource.ENTITY_KILL));
    }

    /** Preserves the former EventBus subscriber isolation so XP failures do not prevent a break. */
    private void awardExperience(UUID player, SkillExperienceReward reward, XpSource source) {
        try {
            skills.addExperience(player, reward.xp(), reward.skillType(), source);
        } catch (RuntimeException failure) {
            log.error("Could not award {} experience for player {} from {}",
                    reward.skillType(), player, source, failure);
        }
    }
}
