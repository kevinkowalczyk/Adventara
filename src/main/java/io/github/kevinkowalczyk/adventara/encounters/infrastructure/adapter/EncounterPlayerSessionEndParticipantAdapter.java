package io.github.kevinkowalczyk.adventara.encounters.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerSessionEndParticipant;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Stops running encounters so that their outcomes are part of the final save. */
@Component
@RequiredArgsConstructor
public class EncounterPlayerSessionEndParticipantAdapter implements PlayerSessionEndParticipant {

    private final EncounterSessionTermination sessions;

    @Override
    public CompletionStage<Void> beforeLogoutSave(UUID player, long generation) {
        return sessions.stopForPlayer(player, generation);
    }

    @Override
    public CompletionStage<Void> beforeShutdownSave() {
        // Only cache-result application is awaited; entity cleanup stays on its schedulers.
        return sessions.shutdownSessions();
    }
}
