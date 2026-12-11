package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.LockResult;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BukkitDialogueMovementLockTest {

    private final UUID playerId = UUID.randomUUID();

    @Mock private Player player;
    @Mock private BukkitDialogueMovementLock.SlownessController slowness;
    @Mock private PotionEffect previousSlowness;

    private BukkitDialogueMovementLock freezeManager;

    @BeforeEach
    void setUp() {
        freezeManager = new BukkitDialogueMovementLock(slowness);
    }

    @Nested
    class Lock {

        @Test
        void restoresFoodAndPreviousSlownessWithoutChangingWalkSpeed() {
            // Arrange
            when(player.getUniqueId()).thenReturn(playerId);
            when(player.getFoodLevel()).thenReturn(20);
            when(slowness.apply(player)).thenReturn(previousSlowness);

            // Act
            LockResult frozen = freezeManager.lock(player);
            freezeManager.unlock(playerId);

            // Assert
            assertThat(frozen).as("a player on foot should be frozen for the dialogue").isEqualTo(LockResult.LOCKED);
            assertThat(freezeManager.isLocked(playerId)).as("ending the dialogue should release the position lock").isFalse();
            verify(player, never()).setWalkSpeed(org.mockito.ArgumentMatchers.anyFloat());
            verify(player, never()).getWalkSpeed();
            verify(player).setVelocity(new Vector());
            verify(player).setFoodLevel(5);
            verify(slowness).apply(player);
            verify(slowness).restore(player, previousSlowness);
            verify(player).setFoodLevel(20);
        }

        @Test
        void keepsTheOriginalFoodLevelWhenFrozenAgain() {
            // Arrange
            when(player.getUniqueId()).thenReturn(playerId);
            when(player.getFoodLevel()).thenReturn(20);
            freezeManager.lock(player);

            // Act
            LockResult frozenAgain = freezeManager.lock(player);
            freezeManager.unlock(playerId);

            // Assert
            assertThat(frozenAgain).as("an active dialogue should remain frozen when freeze is requested again").isEqualTo(LockResult.LOCKED);
            verify(player, never()).setWalkSpeed(org.mockito.ArgumentMatchers.anyFloat());
            verify(player).setFoodLevel(5);
            verify(player).setFoodLevel(20);
            verify(slowness).apply(player);
            verify(slowness).restore(player, null);
        }

        @Test
        void doesNotSeeAnIncreasedFoodLevelWhenAlreadyHungry() {
            // Arrange
            when(player.getUniqueId()).thenReturn(playerId);
            when(player.getFoodLevel()).thenReturn(3);

            // Act
            freezeManager.lock(player);

            // Assert
            verify(player, never()).setFoodLevel(org.mockito.ArgumentMatchers.anyInt());
        }

        @Test
        void leavesAnExistingVehicleUntouched() {
            // Arrange
            when(player.getUniqueId()).thenReturn(playerId);
            when(player.isInsideVehicle()).thenReturn(true);

            // Act
            LockResult frozen = freezeManager.lock(player);

            // Assert
            assertThat(frozen).as("a player riding another entity should not be frozen").isEqualTo(LockResult.REFUSED);
            assertThat(freezeManager.isLocked(playerId)).as("a rejected freeze should leave no position lock").isFalse();
            verify(player, never()).setWalkSpeed(org.mockito.ArgumentMatchers.anyFloat());
        }
    }

    @Nested
    class ReleaseAll {

        @Test
        void releasesActiveDialogueEffects() {
            // Arrange
            when(player.getUniqueId()).thenReturn(playerId);
            when(player.getFoodLevel()).thenReturn(20);
            freezeManager.lock(player);

            // Act
            freezeManager.releaseAll();

            // Assert
            assertThat(freezeManager.isLocked(playerId)).as("shutdown should release the player's dialogue freeze").isFalse();
            verify(slowness).restore(player, null);
            verify(player).setFoodLevel(20);
        }
    }
}
