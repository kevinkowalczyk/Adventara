package de.htwsaar.stl.questplugin.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;

import static java.util.concurrent.Executors.newSingleThreadExecutor;

@Configuration
public class ExecutorsConfig {

    @Bean
    @Qualifier("statusExecutor")
    public Executor statusExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin--Status-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("progressExecutor")
    public Executor progressExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin--Progress-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("skillExecutor")
    public Executor skillExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin--Skill-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("playerDataExecutor")
    public Executor playerDataExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin--PlayerData-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("campaignExecutor")
    public Executor campaignExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin--Campaign-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    @Qualifier("discoveryExecutor")
    public Executor discoveryExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin--Discovery-DB");
            t.setDaemon(true);
            return t;
        });
    }
}
