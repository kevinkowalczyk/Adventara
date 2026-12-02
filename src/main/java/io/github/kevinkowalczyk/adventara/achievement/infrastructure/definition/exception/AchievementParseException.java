package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.exception;



/** Malformed YAML or a shape that cannot be deserialized into raw configuration objects. */
public class AchievementParseException extends RuntimeException {
    public AchievementParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
