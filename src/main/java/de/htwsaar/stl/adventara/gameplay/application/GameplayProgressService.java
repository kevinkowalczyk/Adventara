package de.htwsaar.stl.adventara.gameplay.application;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.domain.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import de.htwsaar.stl.adventara.skills.application.port.inbound.EnemySkillRewardQuery;
import de.htwsaar.stl.adventara.skills.domain.model.SkillExperienceReward;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Coordinates independent quest and skill outcomes synchronously in the caller's context. */
@Service
@Slf4j
@RequiredArgsConstructor
public class GameplayProgressService {

    private final DomainEventPublisher events;
    private final BlockSkillRewardQuery blockRewards;
    private final EnemySkillRewardQuery enemyRewards;
    private final SkillExperienceRecorder skills;

    /**
     * Records one eligible block action; eligibility is decided by the incoming adapter.
     * Resolver calls are side-effect free and XP is awarded at most once for this invocation.
     *
     * @param player the player responsible for the action
     * @param source the snapshot captured before block-changing handlers
     */
    public void recordBlockBreak(UUID player, BlockSource source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(source, "source");
        var reward = blockRewards.resolve(source);
        events.publish(new BlockBrokenEvent(player, source));
        reward.ifPresent(value -> awardExperience(player, value, XpSource.BLOCK_BREAK));
    }

    /**
     * Records one kill attributed by the incoming adapter, retaining the death-time position.
     * This method performs no entity lookup or scheduler switch.
     *
     * @param player the killer determined by the platform event
     * @param source the enemy identity captured at death
     * @param position the killed enemy's position at death, not the player's position
     */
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
