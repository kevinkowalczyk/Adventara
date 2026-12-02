package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarPriority;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DialogueActionbarBlockerTest {
    @Test
    void activeDialogueBlocksOtherPrioritiesButAllowsItsOwnPrompt() {
        UUID player = UUID.randomUUID();
        var blocker = new DialogueActionbarBlocker(id -> id.equals(player));

        assertThat(blocker.blocks(player, ActionbarPriority.WAYFINDER)).isTrue();
        assertThat(blocker.blocks(player, ActionbarPriority.ABILITY)).isTrue();
        assertThat(blocker.blocks(player, ActionbarPriority.DIALOG)).isFalse();
        assertThat(blocker.blocks(UUID.randomUUID(), ActionbarPriority.ABILITY)).isFalse();
    }
}
