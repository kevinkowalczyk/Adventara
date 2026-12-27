package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.testsupport.LogEvents;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YamlDefinitionDirectoryTest {

    private static final String LOGGER = YamlDefinitionDirectory.class.getName();

    @TempDir
    Path folder;

    @Test
    void readsYamlFilesInTheGivenOrderAndIgnoresOthers() throws IOException {
        // Arrange
        write("b.yaml", "second");
        write("a.yml", "first");
        write("notes.txt", "ignored");

        // Act
        List<String> contents = new YamlDefinitionDirectory(folder, "sample")
                .loadAll(List.of("notes.txt", "b.yaml", "a.yml"), YamlDefinitionDirectoryTest::read);

        // Assert
        assertThat(contents).containsExactly("second", "first");
    }

    @Test
    void namesEveryFileOfAFormerFormatInOneException() throws IOException {
        // Arrange
        write("a.yml", "former");
        write("b.yml", "valid");
        write("c.yml", "former");
        write("d.yml", "broken");
        List<String> read = new ArrayList<>();

        // Act
        Throwable thrown = catchThrowable(() -> new YamlDefinitionDirectory(folder, "sample")
                .loadAll(List.of("a.yml", "b.yml", "c.yml", "d.yml"), input -> {
                    String content = read(input);
                    read.add(content);
                    if (content.equals("former")) {
                        throw new FormerFormatException("uses the old sample format", new IllegalStateException());
                    }
                    if (content.equals("broken")) {
                        throw new DefinitionParseException("broken file");
                    }
                    return content;
                }));

        // Assert
        String path = folder.getFileName() + "/";
        assertThat(read).containsExactly("former", "valid", "former", "broken");
        assertThat(thrown).isInstanceOfSatisfying(InvalidDefinitionException.class, exception ->
                assertThat(exception.problems()).containsExactly(
                        path + "a.yml: uses the old sample format",
                        path + "c.yml: uses the old sample format"));
        assertThat(thrown).hasMessageStartingWith("Cannot load sample files of a former format");
    }

    @Test
    void skipsOnlyFilesThatCannotBeParsed() throws IOException {
        // Arrange
        write("a.yml", "broken");
        write("b.yml", "valid");

        // Act
        List<String> contents = new YamlDefinitionDirectory(folder, "sample").loadAll(List.of("a.yml", "b.yml"), input -> {
            String content = read(input);
            if (content.equals("broken")) {
                throw new DefinitionParseException("broken file");
            }
            return content;
        });

        // Assert
        assertThat(contents).containsExactly("valid");
    }

    @Test
    void reportsAMissingFileToTheCaller() {
        // Act
        Throwable thrown = catchThrowable(() -> new YamlDefinitionDirectory(folder, "sample")
                .loadAll(List.of("missing.yml"), YamlDefinitionDirectoryTest::read));

        // Assert
        assertThat(thrown).isInstanceOf(IOException.class);
    }

    @Test
    void leavesOutEmptyFilesAndNamesThemInOneLogLine() throws Throwable {
        // Arrange
        write("a.yml", "");
        write("b.yml", "valid");
        List<String> contents = new ArrayList<>();

        // Act
        List<ILoggingEvent> log = LogEvents.during(LOGGER, () -> contents.addAll(
                new YamlDefinitionDirectory(folder, "sample")
                        .loadAll(List.of("a.yml", "b.yml"), YamlDefinitionDirectoryTest::readUnlessEmpty)));

        // Assert
        assertThat(contents).containsExactly("valid");
        assertThat(log).singleElement().satisfies(event -> {
            assertThat(event.getLevel()).isEqualTo(Level.INFO);
            assertThat(event.getFormattedMessage()).contains("empty sample definition files").contains("[a.yml]");
        });
    }

    @Test
    void reportsAFolderWithoutDefinitionsInOneInfoLine() throws Throwable {
        // Arrange
        write("a.yml", "");
        var missing = new YamlDefinitionDirectory(folder.resolve("missing"), "sample");
        var onlyEmptyFiles = new YamlDefinitionDirectory(folder, "sample");

        // Act
        List<ILoggingEvent> missingLog = LogEvents.during(LOGGER, () ->
                missing.loadAll(List.of(), YamlDefinitionDirectoryTest::readUnlessEmpty));
        List<ILoggingEvent> emptyLog = LogEvents.during(LOGGER, () ->
                onlyEmptyFiles.loadAll(List.of("a.yml"), YamlDefinitionDirectoryTest::readUnlessEmpty));

        // Assert
        assertThat(missingLog).singleElement().satisfies(event -> {
            assertThat(event.getLevel()).isEqualTo(Level.INFO);
            assertThat(event.getFormattedMessage())
                    .isEqualTo("No sample definitions found (missing/ missing or empty)");
            assertThat(event.getThrowableProxy()).isNull();
        });
        assertThat(emptyLog).singleElement().satisfies(event ->
                assertThat(event.getFormattedMessage()).startsWith("No sample definitions found"));
    }

    @Test
    void doesNotCallAFolderEmptyWhenItsOnlyFileIsBroken() throws Throwable {
        // Arrange
        write("a.yml", "broken");

        // Act
        List<ILoggingEvent> log = LogEvents.during(LOGGER, () ->
                new YamlDefinitionDirectory(folder, "sample").loadAll(List.of("a.yml"), input -> {
                    throw new DefinitionParseException("broken file");
                }));

        // Assert
        assertThat(log).singleElement().extracting(ILoggingEvent::getLevel).isEqualTo(Level.ERROR);
    }

    @Test
    void tellsAConfigBeanItsFileButDoesNotLetTheYamlSetIt() throws IOException {
        // Arrange
        write("a.yml", "id: first");
        write("b.yml", "id: second\nsource-file: other.yml");
        var parser = new YamlDefinitionParser<>(Sample.class, "sample");

        // Act
        List<Sample> samples = new YamlDefinitionDirectory(folder, "sample")
                .loadAll(List.of("a.yml", "b.yml"), input -> parser.parse(input).orElse(null));

        // Assert
        assertThat(samples).singleElement().satisfies(sample -> {
            assertThat(sample.getId()).isEqualTo("first");
            assertThat(sample.sourceFile()).isEqualTo(folder.getFileName() + "/a.yml");
        });
    }

    @Getter @Setter
    public static class Sample extends FileDefinitionConfig {
        private String id;
    }

    private static String readUnlessEmpty(InputStream input) {
        String content = read(input);
        return content.isEmpty() ? null : content;
    }

    private void write(String fileName, String content) throws IOException {
        Files.writeString(folder.resolve(fileName), content);
    }

    private static String read(InputStream input) {
        try {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
