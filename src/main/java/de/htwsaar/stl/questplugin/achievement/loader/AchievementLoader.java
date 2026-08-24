package de.htwsaar.stl.questplugin.achievement.loader;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;

import java.util.Collection;
import java.util.Optional;

public interface AchievementLoader {

    // liest die YAML Achievement Datei
    // und gibt eine Sammlung von Achievement Objekten zurück
    Collection<Achievement> loadAllAchievements();

    //lädt ein bestimmtes Achievement anhand seines Typs
    Optional<Achievement> loadAchievement(AchievementType achievementType);

}

