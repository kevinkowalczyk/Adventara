package de.htwsaar.stl.questplugin.achievement.loader.exceptions;

public class AchievementException extends RuntimeException {
    public AchievementException(String message, Throwable e) {
        super(message, e);
    }
}