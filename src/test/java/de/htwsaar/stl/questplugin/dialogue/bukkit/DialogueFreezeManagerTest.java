package de.htwsaar.stl.questplugin.dialogue.bukkit;

import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DialogueFreezeManagerTest {

    private final UUID playerId = UUID.randomUUID();

    @Mock private Player player;
    @Mock private DialogueFreezeManager.SlownessController slowness;
    @Mock private PotionEffect previousSlowness;

    private DialogueFreezeManager freezeManager;

    @BeforeEach
    void setUp() {
        freezeManager = new DialogueFreezeManager(slowness);
    }

    @Test
    void freezeRestoresFoodAndPreviousSlownessWithoutChangingWalkSpeed() {
        // Arrange
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getFoodLevel()).thenReturn(20);
        when(slowness.apply(player)).thenReturn(previousSlowness);

        // Act
        boolean frozen = freezeManager.freeze(player);
        freezeManager.unfreeze(playerId);

        // Assert
        assertThat(frozen).as("a player on foot should be frozen for the dialogue").isTrue();
        assertThat(freezeManager.isFrozen(playerId)).as("ending the dialogue should release the position lock").isFalse();
        verify(player, never()).setWalkSpeed(org.mockito.ArgumentMatchers.anyFloat());
        verify(player, never()).getWalkSpeed();
        verify(player).setVelocity(new Vector());
        verify(player).setFoodLevel(5);
        verify(slowness).apply(player);
        verify(slowness).restore(player, previousSlowness);
        verify(player).setFoodLevel(20);
    }

    @Test
    void repeatedFreezeKeepsTheOriginalFoodLevel() {
        // Arrange
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getFoodLevel()).thenReturn(20);
        freezeManager.freeze(player);

        // Act
        boolean frozenAgain = freezeManager.freeze(player);
        freezeManager.unfreeze(playerId);

        // Assert
        assertThat(frozenAgain).as("an active dialogue should remain frozen when freeze is requested again").isTrue();
        verify(player, never()).setWalkSpeed(org.mockito.ArgumentMatchers.anyFloat());
        verify(player).setFoodLevel(5);
        verify(player).setFoodLevel(20);
        verify(slowness).apply(player);
        verify(slowness).restore(player, null);
    }

    @Test
    void alreadyHungryPlayerDoesNotSeeAnIncreasedFoodLevel() {
        // Arrange
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getFoodLevel()).thenReturn(3);

        // Act
        freezeManager.freeze(player);

        // Assert
        verify(player, never()).setFoodLevel(org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void shutdownReleasesActiveDialogueEffects() {
        // Arrange
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getFoodLevel()).thenReturn(20);
        freezeManager.freeze(player);

        // Act
        freezeManager.releaseAll();

        // Assert
        assertThat(freezeManager.isFrozen(playerId)).as("shutdown should release the player's dialogue freeze").isFalse();
        verify(slowness).restore(player, null);
        verify(player).setFoodLevel(20);
    }

    @Test
    void existingVehicleIsKeptUntouched() {
        // Arrange
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.isInsideVehicle()).thenReturn(true);

        // Act
        boolean frozen = freezeManager.freeze(player);

        // Assert
        assertThat(frozen).as("a player riding another entity should not be frozen").isFalse();
        assertThat(freezeManager.isFrozen(playerId)).as("a rejected freeze should leave no position lock").isFalse();
        verify(player, never()).setWalkSpeed(org.mockito.ArgumentMatchers.anyFloat());
    }
}
