package io.github.kevinkowalczyk.adventara;

import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerSessionEndParticipant;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.shared.application.async.Futures;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class PluginShutdown {

    private final List<PlayerDataPart> parts;
    private final List<PlayerSessionEndParticipant> sessionEndParticipants;

    @PreDestroy
    public void preDestroy() {
        log.info("Plugin Shutdown called..");
        log.info("Saving Players data..");

        // Every change to player data has to be applied before the first part is saved.
        List<CompletableFuture<Void>> pending = sessionEndParticipants.stream()
                .map(participant -> Futures.call(() -> participant.beforeShutdownSave().toCompletableFuture()))
                .toList();
        try {
            Futures.allOf(pending).join();
        } catch (Exception failure) {
            log.error("Failed to finish session work before shutdown saving", failure);
        }

        for (PlayerDataPart part : parts) {
            try {
                part.saveAll();
            } catch (Exception failure) {
                log.error("Failed to save player data of {} during plugin shutdown.",
                        ClassUtils.getUserClass(part).getSimpleName(), failure);
            }
        }

        log.info("Player data saving finished.");
    }
}
