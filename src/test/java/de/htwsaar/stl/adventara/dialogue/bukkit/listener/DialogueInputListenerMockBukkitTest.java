package de.htwsaar.stl.adventara.dialogue.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import de.htwsaar.stl.adventara.dialogue.domain.session.DialogueInput;
import de.htwsaar.stl.adventara.testsupport.FakeDialogueMovementLock;
import de.htwsaar.stl.adventara.testsupport.FixedInput;
import de.htwsaar.stl.adventara.testsupport.RecordingDialogueConversationUseCase;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.Test;

class DialogueInputListenerMockBukkitTest extends MockBukkitTestBase {
    @Test
    void inputEventPassesNeutralInputAndDialogueJumpIsConsumedAsChoice() {
        var player = server.addPlayer();
        DialogueSessionQuery sessions = id -> id.equals(player.getUniqueId());
        var conversations = new RecordingDialogueConversationUseCase();
        var locks = new FakeDialogueMovementLock();
        server.getPluginManager().registerEvents(new DialogueInputListener(conversations, sessions, locks), plugin);

        server.getPluginManager().callEvent(new PlayerInputEvent(player,
                new FixedInput(true, false, false, false, true, true, false)));
        var jump = new PlayerJumpEvent(player, player.getLocation(), player.getLocation().clone().add(0, 1, 0));
        server.getPluginManager().callEvent(jump);

        assertThat(conversations.inputs()).containsExactly(new RecordingDialogueConversationUseCase.InputCall(
                player.getUniqueId(), new DialogueInput(true, false, true, true)));
        assertThat(jump.isCancelled()).isTrue();
    }

    @Test
    void movementLockCancelsTranslationButAllowsOrientationToUpdate() {
        var player = server.addPlayer();
        var conversations = new RecordingDialogueConversationUseCase();
        var locks = new FakeDialogueMovementLock();
        locks.lock(player.getUniqueId());
        var listener = new DialogueInputListener(conversations, id -> false, locks);
        Location from = player.getLocation().clone();
        Location to = from.clone().add(2, 0, 0);
        to.setYaw(45);
        var event = new PlayerMoveEvent(player, from, to);

        server.getPluginManager().registerEvents(listener, plugin);
        server.getPluginManager().callEvent(event);

        assertThat(event.isCancelled()).isTrue();
        assertThat(event.getFrom().getX()).isEqualTo(from.getX());
        assertThat(event.getFrom().getYaw()).isEqualTo(45.0f);
    }
}
