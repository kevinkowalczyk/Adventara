package de.htwsaar.stl.adventara.testsupport.mockbukkit;

import de.htwsaar.stl.adventara.bukkit.gui.MenuClickListener;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import org.junit.jupiter.api.BeforeEach;

/** Registers the production menu listener for real simulated inventory clicks. */
public abstract class MockBukkitMenuTestBase extends MockBukkitTestBase {

    @BeforeEach
    protected void registerMenuListener() {
        server.getPluginManager().registerEvents(
                new MenuClickListener(new TestPlatformTaskScheduler()), plugin);
    }
}
