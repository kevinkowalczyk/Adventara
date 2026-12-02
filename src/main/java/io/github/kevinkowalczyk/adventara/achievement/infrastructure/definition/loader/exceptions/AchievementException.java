package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.exceptions;

public class AchievementException extends RuntimeException {
    public AchievementException(String message, Throwable e) {
        super(message, e);
    }
}