package io.github.kevinkowalczyk.adventara.bootstrap.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class ExecutorsConfig {

    /**
     * The block tracker keeps its own thread: its passes can be long, and on the shared database worker they
     * would delay the logins queued behind them.
     */
    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService blockTrackerExecutor() {
        return Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "Adventara--BlockTracker-DB");
            thread.setDaemon(true);
            return thread;
        });
    }
}
