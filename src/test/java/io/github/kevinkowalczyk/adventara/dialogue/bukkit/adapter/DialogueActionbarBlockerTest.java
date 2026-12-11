package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarPriority;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DialogueActionbarBlockerTest {
    @Test
    void activeDialogueBlocksOtherPrioritiesButAllowsItsOwnPrompt() {
        // Arrange
        UUID player = UUID.randomUUID();
        var blocker = new DialogueActionbarBlocker(id -> id.equals(player));

        // Act
        boolean blocksWayfinder = blocker.blocks(player, ActionbarPriority.WAYFINDER);
        boolean blocksAbility = blocker.blocks(player, ActionbarPriority.ABILITY);
        boolean blocksDialog = blocker.blocks(player, ActionbarPriority.DIALOG);
        boolean blocksOtherPlayer = blocker.blocks(UUID.randomUUID(), ActionbarPriority.ABILITY);

        // Assert
        assertThat(blocksWayfinder).isTrue();
        assertThat(blocksAbility).isTrue();
        assertThat(blocksDialog).isFalse();
        assertThat(blocksOtherPlayer).isFalse();
    }
}
