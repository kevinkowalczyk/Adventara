package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

/** A definition file is not valid YAML or does not fit the shape of its configuration class. */
public class DefinitionParseException extends RuntimeException {

    public DefinitionParseException(String message) {
        super(message);
    }

    public DefinitionParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
