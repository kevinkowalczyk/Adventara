package io.github.kevinkowalczyk.adventara.bootstrap.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import static java.util.concurrent.Executors.newSingleThreadExecutor;

@Configuration
public class ExecutorsConfig {

    @Bean(name = "blockTrackerExecutor", destroyMethod = "shutdown")
    public ScheduledExecutorService blockTrackerExecutor() {
        return Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "Adventara--BlockTracker-DB");
            thread.setDaemon(true);
            return thread;
        });
    }

    @Bean
    @Qualifier("statusExecutor")
    public Executor statusExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Adventara--Status-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("progressExecutor")
    public Executor progressExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Adventara--Progress-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("skillExecutor")
    public Executor skillExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Adventara--Skill-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("playerDataExecutor")
    public Executor playerDataExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Adventara--PlayerData-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("campaignExecutor")
    public Executor campaignExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Adventara--Campaign-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("discoveryExecutor")
    public Executor discoveryExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Adventara--Discovery-DB");
            t.setDaemon(true);
            return t;
        });
    }
    @Bean(name = "encounterExecutor", destroyMethod = "shutdown")
    public Executor encounterExecutor() {
        return newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "Adventara--Encounter-DB");
            thread.setDaemon(true);
            return thread;
        });
    }

}
