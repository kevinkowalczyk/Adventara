package de.htwsaar.stl.adventara.achievement.application.service;

import de.htwsaar.stl.adventara.achievement.application.port.AchievementDefinitionSource;
import de.htwsaar.stl.adventara.achievement.application.port.inbound.AchievementDefinitionQuery;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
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
