package de.htwsaar.stl.questplugin.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;

import static java.util.concurrent.Executors.newSingleThreadExecutor;

@Configuration
public class Executors {

    @Bean(destroyMethod = "shutdown")
    @Qualifier("statusExecutor")
    public Executor statusExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin--Status-DB");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean(destroyMethod = "shutdown")
    @Qualifier("progressExecutor")
    public Executor progressExecutor() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin--Status-DB");
            t.setDaemon(true);
            return t;
        });
    }
}