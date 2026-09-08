package de.htwsaar.stl.questplugin.minecraft.tracker.block;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Coordinates the initialization of the plugin's core components.
 *
 * <p>The initialization order is important: worlds must be registered by the
 * {@link WorldManager} before the {@link BlockTrackerService} starts loading
 * its tracked chunks. This ensures that all worlds have a corresponding
 * persistent world ID before block tracking is initialized.</p>
 */
@Component
@RequiredArgsConstructor
public class PluginInitializer {

    private final WorldManager worldManager;
    private final BlockTrackerService blockTrackerService;

    /**
     * Initializes the plugin components in the required order.
     *
     * <p>This method has to be invoked in the 'onEnable' method after Flyway migrated.</p>
     *
     * <p>First, the {@link WorldManager} registers all currently loaded worlds.
     * Afterward, the {@link BlockTrackerService} initializes the block
     * tracking data for all currently loaded chunks.</p>
     */
    public void initialize() {
        worldManager.initialize();
        blockTrackerService.initialize();
    }
}