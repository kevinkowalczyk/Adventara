package de.htwsaar.stl.questplugin.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;

import static java.util.concurrent.Executors.newSingleThreadExecutor;

@Configuration
public class Executors {

    @Bean
    public ExecutorService executorService() {
        return newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "QuestPlugin-DB");
            t.setDaemon(true);
            return t;
        });
    }
}