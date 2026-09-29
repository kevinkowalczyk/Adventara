package de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;

import java.io.InputStream;
import java.util.Map;

public interface AchievementParser {

    // liest die YAML Daten aus dem inputStream und
    // erstellt daraus eine Sammlung von Achievement Objekten
    Map<AchievementType, Achievement> parse(InputStream inputStream);

}
