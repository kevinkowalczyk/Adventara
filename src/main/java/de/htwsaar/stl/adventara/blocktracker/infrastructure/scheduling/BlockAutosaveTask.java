package de.htwsaar.stl.adventara.blocktracker.infrastructure.scheduling;

import de.htwsaar.stl.adventara.blocktracker.application.port.PlacedBlockSync;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockAutosaveTask {

    private final PlacedBlockSync sync;

    @Scheduled(fixedRate = 2 * 60 * 1000)
    public void saveAll() {
        sync.requestSync();
    }
}
