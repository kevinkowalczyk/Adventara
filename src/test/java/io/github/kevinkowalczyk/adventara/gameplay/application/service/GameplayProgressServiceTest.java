package io.github.kevinkowalczyk.adventara.gameplay.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.gameplay.application.port.outbound.ActionExperiencePort;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.ItemCraftedEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class GameplayProgressServiceTest {

    private static final UUID PLAYER = UUID.fromString("cfb9424d-1154-4523-b506-325b85af1271");
    private static final BlockSource BLOCK = new BlockSource(BlockKey.minecraft("oak_log"), true, false);
    private static final EnemyKey ENEMY = EnemyKey.minecraft("zombie");
    private static final ItemKey PICKAXE = new ItemKey("minecraft:iron_pickaxe");
    private static final WorldPosition DEATH = new WorldPosition("death_world", 13.5, -27.25);

    /** Published events and awards in the order they happened. */
    private final List<Object> outcomes = new ArrayList<>();
    private final RecordingExperience experience = new RecordingExperience();
    private final GameplayProgressService service = new GameplayProgressService(outcomes::add, experience);

    @Nested
    class RecordBlockBreak {

        @Test
        void publishesTheBreakAndThenAwardsItsExperienceOnce() {
            // Act
            service.recordBlockBreak(PLAYER, BLOCK);

            // Assert
            assertThat(outcomes).hasSize(2);
            assertThat(outcomes.getFirst()).isInstanceOfSatisfying(BlockBrokenEvent.class, event -> {
                assertThat(event.getPlayer()).isEqualTo(PLAYER);
                assertThat(event.getSource()).isSameAs(BLOCK);
            });
            assertThat(outcomes.getLast()).isEqualTo(new Award(PLAYER, BLOCK));
        }
    }

    @Nested
    class RecordEntityKill {

        @Test
        void publishesTheKillWithItsDeathPositionAndThenAwardsItsExperienceOnce() {
            // Act
            service.recordEntityKill(PLAYER, ENEMY, DEATH);

            // Assert
            assertThat(outcomes).hasSize(2);
            assertThat(outcomes.getFirst()).isInstanceOfSatisfying(EntityKillEvent.class, event -> {
                assertThat(event.getPlayer()).isEqualTo(PLAYER);
                assertThat(event.getSource()).isSameAs(ENEMY);
                assertThat(event.getPosition()).isSameAs(DEATH);
            });
            assertThat(outcomes.getLast()).isEqualTo(new Award(PLAYER, ENEMY));
        }
    }

    @Nested
    class RecordItemCraft {

        @Test
        void publishesTheCraftWithoutAwardingExperience() {
            // Act
            service.recordItemCraft(PLAYER, PICKAXE, 3);

            // Assert
            assertThat(outcomes).singleElement().isInstanceOfSatisfying(ItemCraftedEvent.class, event -> {
                assertThat(event.getPlayer()).isEqualTo(PLAYER);
                assertThat(event.getItem()).isEqualTo(PICKAXE);
                assertThat(event.getAmount()).isEqualTo(3);
            });
            assertThat(experience.attempts).isZero();
        }

        @Test
        void rejectsMissingIdentityOrNonPositiveAmountBeforePublication() {
            // Act & Assert
            assertThatThrownBy(() -> service.recordItemCraft(null, PICKAXE, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> service.recordItemCraft(PLAYER, null, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> service.recordItemCraft(PLAYER, PICKAXE, 0))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.recordItemCraft(PLAYER, PICKAXE, -2))
                    .isInstanceOf(IllegalArgumentException.class);

            // Assert
            assertThat(outcomes).isEmpty();
            assertThat(experience.attempts).isZero();
        }
    }

    @Nested
    class RecordActions {

        @Test
        void aFailedAwardDoesNotReachTheCaller() {
            // Arrange
            experience.failure = new IllegalStateException("XP service unavailable");

            // Act & Assert
            assertThatCode(() -> service.recordBlockBreak(PLAYER, BLOCK)).doesNotThrowAnyException();
            assertThatCode(() -> service.recordEntityKill(PLAYER, ENEMY, DEATH)).doesNotThrowAnyException();

            // Assert
            assertThat(outcomes).hasExactlyElementsOfTypes(BlockBrokenEvent.class, EntityKillEvent.class);
            assertThat(experience.attempts).isEqualTo(2);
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
            assertThat(outcomes).isEmpty();
            assertThat(experience.attempts).isZero();
        }
    }

    private record Award(UUID player, Object source) {
    }

    private final class RecordingExperience implements ActionExperiencePort {
        private RuntimeException failure;
        private int attempts;

        @Override
        public void awardForBlockBreak(UUID player, BlockSource source) {
            award(new Award(player, source));
        }

        @Override
        public void awardForEntityKill(UUID player, EnemyKey source) {
            award(new Award(player, source));
        }

        private void award(Award award) {
            attempts++;
            if (failure != null) {
                throw failure;
            }
            outcomes.add(award);
        }
    }
}
