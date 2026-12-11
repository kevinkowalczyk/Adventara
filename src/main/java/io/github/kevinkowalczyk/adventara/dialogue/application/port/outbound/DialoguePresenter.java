package io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueView;
import java.util.UUID;

/** Shows conversation nodes to a player. Implementations own all platform access. */
public interface DialoguePresenter {
    /** Shows or refreshes the node; does nothing when the player is not available. */
    void show(UUID player, DialogueView view);

    /** Called when the session ended. Implementations may have nothing to clean up. */
    void close(UUID player, UUID sessionId);

    /** Tells the player the conversation could not start right now. */
    void cannotStart(UUID player);
}
