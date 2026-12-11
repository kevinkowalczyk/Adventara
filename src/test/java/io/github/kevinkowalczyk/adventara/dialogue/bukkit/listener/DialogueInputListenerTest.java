package io.github.kevinkowalczyk.adventara.dialogue.bukkit.listener;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueMovementLock;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueInput;
import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DialogueInputListenerTest {

    private final UUID playerId = UUID.randomUUID();

    @Mock private DialogueConversationUseCase conversations;
    @Mock private DialogueSessionQuery sessions;
    @Mock private DialogueMovementLock freezeManager;
    @Mock private Player player;
    @Mock private PlayerMoveEvent moveEvent;
    @Mock private PlayerInputEvent inputEvent;
    @Mock private PlayerJumpEvent jumpEvent;
    @Mock private Input input;
    @Mock private World world;

    @Nested
    class Movement {

        @Test
        void cancelsPositionalMovementAtTheDialogueAnchorWithoutLockingView() {
            // Arrange
            Location anchor = new Location(world, 1.5, 64, 2.5);
            Location requested = new Location(world, 2.0, 64, 2.5, 90, 15);
            when(moveEvent.hasChangedPosition()).thenReturn(true);
            when(moveEvent.getPlayer()).thenReturn(player);
            when(moveEvent.getFrom()).thenReturn(anchor);
            when(moveEvent.getTo()).thenReturn(requested);
            when(player.getUniqueId()).thenReturn(playerId);
            when(freezeManager.isLocked(playerId)).thenReturn(true);
            DialogueInputListener listener = new DialogueInputListener(conversations, sessions, freezeManager);
            ArgumentCaptor<Location> correctedPosition = ArgumentCaptor.forClass(Location.class);

            // Act
            listener.onMove(moveEvent);

            // Assert
            verify(moveEvent).setFrom(correctedPosition.capture());
            verify(moveEvent).setCancelled(true);
            verify(moveEvent, never()).setTo(org.mockito.ArgumentMatchers.any(Location.class));
            assertThat(correctedPosition.getValue().getX()).as("walking should stay at the dialogue anchor").isEqualTo(1.5);
            assertThat(correctedPosition.getValue().getYaw()).as("the player should still be able to turn their view")
                    .isEqualTo(90);
            assertThat(correctedPosition.getValue().getPitch()).as("the player should still be able to look up and down")
                    .isEqualTo(15);
        }

        @Test
        void doesNotCorrectPositionWhenTurningInPlace() {
            // Arrange
            DialogueInputListener listener = new DialogueInputListener(conversations, sessions, freezeManager);

            // Act
            listener.onMove(moveEvent);

            // Assert
            verify(moveEvent, never()).setCancelled(true);
            verify(freezeManager, never()).isLocked(playerId);
        }
    }

    @Nested
    class Jump {

        @Test
        void confirmingFinalChoiceCancelsItsJumpAfterDialogueEnds() {
            // Arrange
            DialogueInputListener listener = new DialogueInputListener(conversations, sessions, freezeManager);
            when(inputEvent.getPlayer()).thenReturn(player);
            when(inputEvent.getInput()).thenReturn(input);
            when(input.isJump()).thenReturn(true);
            when(player.getUniqueId()).thenReturn(playerId);
            when(sessions.isActive(playerId)).thenReturn(true);
            when(jumpEvent.getPlayer()).thenReturn(player);
            when(jumpEvent.getFrom()).thenReturn(new Location(world, 1, 64, 2, 10, 0));
            when(jumpEvent.getTo()).thenReturn(new Location(world, 1, 65, 2, 95, 20));

            // Act
            listener.onInput(inputEvent);
            listener.onJump(jumpEvent);

            // Assert
            verify(conversations).handleInput(playerId, new DialogueInput(false, false, true, false));
            verify(jumpEvent).setCancelled(true);
            ArgumentCaptor<Location> correctedJump = ArgumentCaptor.forClass(Location.class);
            verify(jumpEvent).setFrom(correctedJump.capture());
            assertThat(correctedJump.getValue().getY()).as("the jump should return to the previous height").isEqualTo(64);
            assertThat(correctedJump.getValue().getYaw()).as("canceling the jump should retain the new view direction")
                    .isEqualTo(95);
        }

        @Test
        void releasingDialogueJumpDoesNotCancelTheNextOrdinaryJump() {
            // Arrange
            DialogueInputListener listener = new DialogueInputListener(conversations, sessions, freezeManager);
            when(inputEvent.getPlayer()).thenReturn(player);
            when(inputEvent.getInput()).thenReturn(input);
            when(input.isJump()).thenReturn(true);
            when(player.getUniqueId()).thenReturn(playerId);
            when(sessions.isActive(playerId)).thenReturn(true);
            when(jumpEvent.getPlayer()).thenReturn(player);

            // Act
            listener.onInput(inputEvent);
            when(input.isJump()).thenReturn(false);
            listener.onInput(inputEvent);
            listener.onJump(jumpEvent);

            // Assert
            verify(jumpEvent, never()).setCancelled(true);
        }
    }
}
