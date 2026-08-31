package de.htwsaar.stl.questplugin.minecraft.tracker.block.autosave;

import de.htwsaar.stl.questplugin.minecraft.tracker.block.BlockTrackerService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockAutosaveTask {

    private final BlockTrackerService blockTrackerService;

    @Scheduled(fixedRate = 2 * 60 * 1000)
    public void saveAll() {
        blockTrackerService.saveAll();
    }
}