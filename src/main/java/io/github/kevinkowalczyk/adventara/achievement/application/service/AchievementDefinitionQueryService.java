package io.github.kevinkowalczyk.adventara.achievement.application.service;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementDefinitionSource;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementDefinitionQuery;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves definitions from the startup catalogue. */
@Service
@RequiredArgsConstructor
public class AchievementDefinitionQueryService implements AchievementDefinitionQuery {
    private final AchievementDefinitionSource definitions;

    @Override
    public Optional<Achievement> definition(String achievementId) {
        return definitions.getAchievement(achievementId);
    }
}
