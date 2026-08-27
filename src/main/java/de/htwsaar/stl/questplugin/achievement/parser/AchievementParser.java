package de.htwsaar.stl.questplugin.achievement.parser;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;

import java.io.InputStream;
import java.util.Map;

public interface AchievementParser {

    // liest die YAML Daten aus dem inputStream und
    // erstellt daraus eine Sammlung von Achievement Objekten
    Map<AchievementType, Achievement> parse(InputStream inputStream);

}
