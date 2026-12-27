package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

/**
 * A definition file is written in a former format. Unlike other files that cannot be parsed, it stops the start:
 * skipping it would make its definition disappear although it was never wrong.
 */
public class FormerFormatException extends DefinitionParseException {

    /** @param message reads well behind the path of the file, e.g. {@code uses the old quest format; ...} */
    public FormerFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
