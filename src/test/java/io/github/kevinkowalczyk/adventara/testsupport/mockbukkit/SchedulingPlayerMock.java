package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import java.util.UUID;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Player whose entity-scheduler tasks can be cancelled, see {@link CancellableEntityScheduler}. */
public class SchedulingPlayerMock extends PlayerMock {

    private final EntityScheduler scheduler = new CancellableEntityScheduler();

    public SchedulingPlayerMock(ServerMock server, String name) {
        super(server, name, UUID.randomUUID());
    }

    @Override
    public EntityScheduler getScheduler() {
        return scheduler;
    }
}
