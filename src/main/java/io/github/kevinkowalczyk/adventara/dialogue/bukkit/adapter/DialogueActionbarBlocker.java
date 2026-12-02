package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarBlocker;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarPriority;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Keeps abilities and the wayfinder off the action bar while a conversation shows its choices. */
@Component
@RequiredArgsConstructor
public class DialogueActionbarBlocker implements ActionbarBlocker {

    private final DialogueSessionQuery dialogueSessions;

    @Override
    public boolean blocks(UUID playerId, ActionbarPriority priority) {
        return priority != ActionbarPriority.DIALOG && dialogueSessions.isActive(playerId);
    }
}
