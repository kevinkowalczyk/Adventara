package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Reads an optional file that holds all definitions of one kind. A missing file and a file without
 * definitions mean the same: there are none, which is worth one log line but no error.
 */
@Slf4j
public final class YamlDefinitionFile {

    private final Path file;
    private final String kind;

    /** @param kind what the file defines, for the log, e.g. {@code NPC} */
    public YamlDefinitionFile(Path file, String kind) {
        this.file = Objects.requireNonNull(file, "file");
        this.kind = Objects.requireNonNull(kind, "kind");
    }

    /**
     * @param parser converts the file and reports a bad one with {@link DefinitionParseException}
     * @param isEmpty whether the parsed file has no definitions
     * @return the parsed file, or empty if it is missing or has no definitions
     * @throws IOException if the file exists but cannot be read
     */
    public <T> Optional<T> load(Function<InputStream, T> parser, Predicate<T> isEmpty) throws IOException {
        try (InputStream inputStream = Files.newInputStream(file)) {
            T config = parser.apply(inputStream);
            if (!isEmpty.test(config)) {
                return Optional.of(config);
            }
        } catch (NoSuchFileException missing) {
            // The file is optional; handled like an empty one below.
        }
        log.info("No {} definitions found ({} missing or empty)", kind, file.getFileName());
        return Optional.empty();
    }
}
