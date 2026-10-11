package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.dialogue.application.model.DialogueView;
import de.htwsaar.stl.adventara.dialogue.application.port.DialoguePresenter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Records what the player would have been shown. */
public final class RecordingDialoguePresenter implements DialoguePresenter {
    private final List<DialogueView> views = new ArrayList<>();
    private final List<UUID> closedSessions = new ArrayList<>();
    private int cannotStart;

    public List<DialogueView> views() {
        return List.copyOf(views);
    }

    public DialogueView lastView() {
        return views.getLast();
    }

    public List<UUID> closedSessions() {
        return List.copyOf(closedSessions);
    }

    public int cannotStartCount() {
        return cannotStart;
    }

    @Override
    public void show(UUID player, DialogueView view) {
        views.add(view);
    }

    @Override
    public void close(UUID player, UUID sessionId) {
        closedSessions.add(sessionId);
    }

    @Override
    public void cannotStart(UUID player) {
        cannotStart++;
    }
}
