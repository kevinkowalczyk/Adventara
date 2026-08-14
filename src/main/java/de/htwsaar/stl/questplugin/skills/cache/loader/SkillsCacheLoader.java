package de.htwsaar.stl.questplugin.skills.cache.loader;

import de.htwsaar.stl.questplugin.skills.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.skills.service.SkillProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
public class SkillsCacheLoader {

    private final SkillPersistenceService skillPersistenceService;
    @Qualifier("skillExecutor")
    private final Executor dbExecutor;

    public CompletableFuture<Void> loadPlayer(UUID player) {
        return CompletableFuture.runAsync(() ->
                skillPersistenceService.loadPlayer(player), dbExecutor);
    }
}
