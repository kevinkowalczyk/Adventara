package io.github.kevinkowalczyk.adventara.skills.domain.progression.experience;

public class UnsupportedExperienceCurveException extends RuntimeException {
    public UnsupportedExperienceCurveException(String message) {
        super(message);
    }
}
