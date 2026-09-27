package de.htwsaar.stl.questplugin.dialogue.bukkit;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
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
    @Mock private World world;

    private DialogueFreezeManager freezeManager;

    @BeforeEach
    void setUp() {
        freezeManager = new DialogueFreezeManager();
    }

    @Test
    void freezePreservesPositionAndRestoresWalkSpeed() {
        // Arrange
        Location originalLocation = new Location(world, 1.5, 64, 2.5);
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getLocation()).thenReturn(originalLocation);
        when(player.getWalkSpeed()).thenReturn(0.35f);

        // Act
        boolean frozen = freezeManager.freeze(player);
        Location lockedLocation = freezeManager.lockedLocation(playerId);
        freezeManager.unfreeze(playerId);

        // Assert
        assertThat(frozen).as("a player on foot should be frozen for the dialogue").isTrue();
        assertThat(lockedLocation).as("the lock should preserve the player's starting position")
                .isEqualTo(originalLocation).isNotSameAs(originalLocation);
        assertThat(freezeManager.isFrozen(playerId)).as("ending the dialogue should release the position lock").isFalse();
        verify(player).setWalkSpeed(0.0f);
        verify(player).setVelocity(new Vector());
        verify(player).setWalkSpeed(0.35f);
    }

    @Test
    void returnedPositionCannotChangeTheStoredLock() {
        // Arrange
        Location originalLocation = new Location(world, 1.5, 64, 2.5);
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getLocation()).thenReturn(originalLocation);
        freezeManager.freeze(player);

        // Act
        Location returnedLocation = freezeManager.lockedLocation(playerId);
        returnedLocation.setX(99);

        // Assert
        assertThat(freezeManager.lockedLocation(playerId).getX())
                .as("callers should not be able to move the stored position lock")
                .isEqualTo(1.5);
    }

    @Test
    void repeatedFreezeKeepsTheOriginalWalkSpeed() {
        // Arrange
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getLocation()).thenReturn(new Location(world, 1, 64, 2));
        when(player.getWalkSpeed()).thenReturn(0.35f);
        freezeManager.freeze(player);

        // Act
        boolean frozenAgain = freezeManager.freeze(player);
        freezeManager.unfreeze(playerId);

        // Assert
        assertThat(frozenAgain).as("an active dialogue should remain frozen when freeze is requested again").isTrue();
        verify(player).setWalkSpeed(0.0f);
        verify(player).setWalkSpeed(0.35f);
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
        verify(player, never()).getLocation();
        verify(player, never()).setWalkSpeed(org.mockito.ArgumentMatchers.anyFloat());
    }
}
