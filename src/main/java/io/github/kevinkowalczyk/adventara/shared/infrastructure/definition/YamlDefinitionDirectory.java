package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Reads a folder with one definition per file. A file that cannot be parsed is logged and skipped, so the
 * other definitions of the folder stay usable; a file that cannot be read stops the loading.
 */
@Slf4j
public final class YamlDefinitionDirectory {

    private final Path directory;

    public YamlDefinitionDirectory(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory");
    }

    /**
     * @param fileNames files of the folder; names without a {@code .yml} or {@code .yaml} extension are ignored
     * @param parser converts one file and reports a bad one with {@link DefinitionParseException}
     * @return what the parser returned, in the order of the file names; contains {@code null} if the parser returned it
     * @throws IOException if a file is missing or cannot be read
     */
    public <T> List<T> loadAll(List<String> fileNames, Function<InputStream, T> parser) throws IOException {
        List<T> definitions = new ArrayList<>();
        for (String fileName : fileNames.stream().filter(YamlDefinitionDirectory::isYaml).toList()) {
            Path file = directory.resolve(fileName);
            try (InputStream inputStream = Files.newInputStream(file)) {
                definitions.add(parser.apply(inputStream));
            } catch (DefinitionParseException exception) {
                log.error("Skipping definition file {}", file, exception);
            }
        }
        return Collections.unmodifiableList(definitions);
    }

    private static boolean isYaml(String fileName) {
        return fileName.endsWith(".yml") || fileName.endsWith(".yaml");
    }
}
