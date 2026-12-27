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
 * Reads an optional folder with one definition per file. A file that cannot be parsed is logged and
 * skipped, so the other definitions of the folder stay usable; an empty file defines nothing; a file that
 * cannot be read stops the loading. Files of a former format ({@link FormerFormatException}) stop it too, after
 * the whole folder was read, so that one start names all of them.
 */
@Slf4j
public final class YamlDefinitionDirectory {

    private final Path directory;
    private final String kind;

    /** @param kind what the files define, for the log, e.g. {@code campaign} */
    public YamlDefinitionDirectory(Path directory, String kind) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.kind = Objects.requireNonNull(kind, "kind");
    }

    /**
     * @param fileNames files of the folder, null or empty if it has none; names without a {@code .yml} or
     *                  {@code .yaml} extension are ignored
     * @param parser converts one file, returns null for an empty one and reports a bad one with
     *               {@link DefinitionParseException}, or {@link FormerFormatException} for a former format
     * @return the parsed definitions in the order of the file names, without the empty files
     * @throws IOException if a file is missing or cannot be read
     * @throws InvalidDefinitionException naming every file of a former format, if there is one
     */
    public <T> List<T> loadAll(List<String> fileNames, Function<InputStream, T> parser) throws IOException {
        List<T> definitions = new ArrayList<>();
        List<String> emptyFiles = new ArrayList<>();
        ConfigProblems formerFormat = new ConfigProblems();
        boolean skippedBrokenFile = false;
        for (String fileName : yamlFiles(fileNames)) {
            Path file = directory.resolve(fileName);
            try (InputStream inputStream = Files.newInputStream(file)) {
                T definition = parser.apply(inputStream);
                if (definition == null) {
                    emptyFiles.add(fileName);
                    continue;
                }
                if (definition instanceof FileDefinitionConfig config) {
                    config.loadedFrom(pathInDataFolder(fileName));
                }
                definitions.add(definition);
            } catch (FormerFormatException exception) {
                formerFormat.in(pathInDataFolder(fileName)).addWithoutPath(exception.getMessage());
            } catch (DefinitionParseException exception) {
                log.error("Skipping definition file {}", file, exception);
                skippedBrokenFile = true;
            }
        }
        formerFormat.throwIfAny("Cannot load " + kind + " files of a former format");
        if (definitions.isEmpty() && !skippedBrokenFile) {
            log.info("No {} definitions found ({}/ missing or empty)", kind, directory.getFileName());
        } else if (!emptyFiles.isEmpty()) {
            log.info("Ignoring empty {} definition files in {}/: {}", kind, directory.getFileName(), emptyFiles);
        }
        return Collections.unmodifiableList(definitions);
    }

    private String pathInDataFolder(String fileName) {
        return directory.getFileName() + "/" + fileName;
    }

    private static List<String> yamlFiles(List<String> fileNames) {
        return fileNames == null ? List.of() : fileNames.stream().filter(YamlDefinitionDirectory::isYaml).toList();
    }

    private static boolean isYaml(String fileName) {
        return fileName.endsWith(".yml") || fileName.endsWith(".yaml");
    }
}
