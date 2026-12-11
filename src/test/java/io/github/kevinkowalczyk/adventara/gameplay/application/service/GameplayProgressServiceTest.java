package io.github.kevinkowalczyk.adventara.gameplay.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GameplayProgressServiceTest {

    private static final UUID PLAYER = UUID.fromString("cfb9424d-1154-4523-b506-325b85af1271");
    private static final BlockSource BLOCK = new BlockSource(BlockKey.minecraft("oak_log"), true, false);
    private static final EnemyKey ENEMY = EnemyKey.minecraft("zombie");
    private static final WorldPosition DEATH = new WorldPosition("death_world", 13.5, -27.25);

    private final CapturedActions actions = new CapturedActions();
    private final RecordingSkills skills = new RecordingSkills();
    private Optional<SkillExperienceReward> blockReward = Optional.empty();
    private Optional<SkillExperienceReward> enemyReward = Optional.empty();
    private BlockSource rewardedBlock;
    private EnemyKey rewardedEnemy;
    private final GameplayProgressService service = new GameplayProgressService(
            actions,
            source -> {
                rewardedBlock = source;
                return blockReward;
            },
            source -> {
                rewardedEnemy = source;
                return enemyReward;
            }, skills);

    @Nested
    class RecordBlockBreak {

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void resolvesQuestAndXpIndependently(boolean xp) {
            // Arrange
            blockReward = xp ? Optional.of(new SkillExperienceReward(SkillType.WOODCUTTING, 5))
                    : Optional.empty();

            // Act
            service.recordBlockBreak(PLAYER, BLOCK);

            // Assert
            assertThat(rewardedBlock).isSameAs(BLOCK);
            assertThat(actions.blocks).hasSize(1);
            assertThat(actions.blocks.getFirst().getSource()).isSameAs(BLOCK);
            assertThat(actions.blocks.getFirst().getPlayer()).isEqualTo(PLAYER);
            assertThat(actions.kills).isEmpty();
            assertThat(skills.awards).hasSize(xp ? 1 : 0);
            if (xp) {
                assertThat(skills.awards).containsExactly(
                        new Award(PLAYER, 5, SkillType.WOODCUTTING, XpSource.BLOCK_BREAK));
            }
        }
    }

    @Nested
    class RecordEntityKill {

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void retainsDeathPositionAndAwardsXpOnce(boolean xp) {
            // Arrange
            enemyReward = xp ? Optional.of(new SkillExperienceReward(SkillType.COMBAT, 2))
                    : Optional.empty();

            // Act
            service.recordEntityKill(PLAYER, ENEMY, DEATH);

            // Assert
            assertThat(rewardedEnemy).isSameAs(ENEMY);
            assertThat(actions.kills).hasSize(1);
            assertThat(actions.kills.getFirst().getSource()).isSameAs(ENEMY);
            assertThat(actions.kills.getFirst().getPlayer()).isEqualTo(PLAYER);
            assertThat(actions.kills.getFirst().getPosition()).isSameAs(DEATH);
            assertThat(actions.blocks).isEmpty();
            assertThat(skills.awards).hasSize(xp ? 1 : 0);
            if (xp) {
                assertThat(skills.awards).containsExactly(
                        new Award(PLAYER, 2, SkillType.COMBAT, XpSource.ENTITY_KILL));
            }
        }
    }

    @Nested
    class RecordActions {

        @Test
        void doesNotAddAnEventSubscriberThatAwardsXpAgain() {
            // Arrange
            blockReward = Optional.of(new SkillExperienceReward(SkillType.WOODCUTTING, 5));
            enemyReward = Optional.of(new SkillExperienceReward(SkillType.COMBAT, 2));

            // Act
            service.recordBlockBreak(PLAYER, BLOCK);
            service.recordEntityKill(PLAYER, ENEMY, DEATH);
            actions.publish(actions.blocks.getFirst());
            actions.publish(actions.kills.getFirst());

            // Assert
            assertThat(skills.awards).containsExactly(
                    new Award(PLAYER, 5, SkillType.WOODCUTTING, XpSource.BLOCK_BREAK),
                    new Award(PLAYER, 2, SkillType.COMBAT, XpSource.ENTITY_KILL));
        }

        @Test
        void preservesSubscriberFailureIsolationForSyntheticBreaks() {
            // Arrange
            blockReward = Optional.of(new SkillExperienceReward(SkillType.WOODCUTTING, 5));
            enemyReward = Optional.of(new SkillExperienceReward(SkillType.COMBAT, 2));
            skills.failure = new IllegalStateException("XP service unavailable");

            // Act & Assert
            assertThatCode(() -> service.recordBlockBreak(PLAYER, BLOCK)).doesNotThrowAnyException();
            assertThatCode(() -> service.recordEntityKill(PLAYER, ENEMY, DEATH)).doesNotThrowAnyException();

            // Assert
            assertThat(actions.blocks).hasSize(1);
            assertThat(actions.kills).hasSize(1);
            assertThat(skills.attempts).isEqualTo(2);
        }

        @Test
        void rejectsMissingIdentityOrSnapshotsBeforePublication() {
            // Act & Assert
            assertThatThrownBy(() -> service.recordBlockBreak(null, BLOCK))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> service.recordBlockBreak(PLAYER, null))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> service.recordEntityKill(null, ENEMY, DEATH))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> service.recordEntityKill(PLAYER, null, DEATH))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> service.recordEntityKill(PLAYER, ENEMY, null))
                    .isInstanceOf(NullPointerException.class);

            // Assert
            assertThat(skills.awards).isEmpty();
            assertThat(actions.blocks).isEmpty();
            assertThat(actions.kills).isEmpty();
        }
    }

    private static final class CapturedActions implements DomainEventPublisher {
        private final List<BlockBrokenEvent> blocks = new ArrayList<>();
        private final List<EntityKillEvent> kills = new ArrayList<>();

        @Override
        public void publish(DomainEvent event) {
            if (event instanceof BlockBrokenEvent block) {
                blocks.add(block);
            } else if (event instanceof EntityKillEvent kill) {
                kills.add(kill);
            }
        }
    }

    private record Award(UUID player, long amount, SkillType skill, XpSource source) {
    }

    private static final class RecordingSkills implements SkillExperienceRecorder {
        private final List<Award> awards = new ArrayList<>();
        private RuntimeException failure;
        private int attempts;

        @Override
        public void addExperience(UUID player, long amount, SkillType skillType, XpSource source) {
            attempts++;
            if (failure != null) {
                throw failure;
            }
            awards.add(new Award(player, amount, skillType, source));
        }
    }
}
