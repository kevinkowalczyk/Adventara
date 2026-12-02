package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.exception;

import java.util.List;

/** All semantic errors encountered while validating one achievement catalogue. */
public class AchievementValidationException extends RuntimeException {
    private final List<String> errors;

    public AchievementValidationException(List<String> errors) {
        super("Invalid achievements.yml:\n - " + String.join("\n - ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
