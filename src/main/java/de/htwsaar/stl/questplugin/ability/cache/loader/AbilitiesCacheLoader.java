package de.htwsaar.stl.questplugin.ability.cache.loader;

import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
public class AbilitiesCacheLoader {

    private final AbilityService abilityService;
    @Qualifier("abilityExecutor")
    private final Executor dbExecutor;

    public CompletableFuture<Void> loadPlayer(UUID player) {
        return CompletableFuture.runAsync(() ->
                abilityService.loadPlayer(player), dbExecutor);
    }
}
