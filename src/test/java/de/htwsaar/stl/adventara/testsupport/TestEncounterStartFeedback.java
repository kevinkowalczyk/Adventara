package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.encounters.application.port.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartResult;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/** Records start feedback so core integration tests can inspect delivery without a server. */
public class TestEncounterStartFeedback implements EncounterStartFeedback {
    private final List<Message> messages = new CopyOnWriteArrayList<>();

    @Override
    public void send(UUID playerId, EncounterStartResult result) {
        messages.add(new Message(playerId, result));
    }

    public List<Message> messages() {
        return List.copyOf(messages);
    }

    public record Message(UUID playerId, EncounterStartResult result) {}
}
