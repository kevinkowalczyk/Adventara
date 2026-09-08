package de.htwsaar.stl.questplugin.minecraft.tracker.block;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PluginInitializer {

    private final WorldManager worldManager;
    private final BlockTrackerService blockTrackerService;

    @PostConstruct
    public void initialize() {
        worldManager.initialize();
        blockTrackerService.initialize();
    }
}