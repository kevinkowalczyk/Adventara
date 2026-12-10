package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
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
