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
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YamlDefinitionFileTest {

    @TempDir
    Path folder;

    @Nested
    class Load {

        @Test
        void returnsTheParsedFileWithoutLogging() throws Throwable {
            // Arrange
            Files.writeString(folder.resolve("samples.yml"), "content");

            // Act
            Result result = load();

            // Assert
            assertThat(result.config()).contains("content");
            assertThat(result.log()).isEmpty();
        }

        @Test
        void treatsAMissingAndAnEmptyFileAlike() throws Throwable {
            // Act
            Result missing = load();
            Files.writeString(folder.resolve("samples.yml"), "");
            Result empty = load();

            // Assert
            assertThat(List.of(missing, empty)).allSatisfy(result -> {
                assertThat(result.config()).isEmpty();
                assertThat(result.log()).singleElement().satisfies(event -> {
                    assertThat(event.getLevel()).isEqualTo(Level.INFO);
                    assertThat(event.getFormattedMessage())
                            .isEqualTo("No sample definitions found (samples.yml missing or empty)");
                    assertThat(event.getThrowableProxy()).isNull();
                });
            });
        }

        @Test
        void reportsAFileThatExistsButCannotBeRead() throws IOException {
            // Arrange
            Files.createDirectory(folder.resolve("samples.yml"));

            // Act
            Throwable thrown = catchThrowable(YamlDefinitionFileTest.this::load);

            // Assert
            assertThat(thrown).isInstanceOfAny(IOException.class, UncheckedIOException.class);
        }
    }

    private Result load() throws Throwable {
        AtomicReference<Optional<String>> config = new AtomicReference<>();
        List<ILoggingEvent> log = LogEvents.during(YamlDefinitionFile.class.getName(), () -> config.set(
                new YamlDefinitionFile(folder.resolve("samples.yml"), "sample")
                        .load(YamlDefinitionFileTest::read, String::isEmpty)));
        return new Result(config.get(), log);
    }

    private static String read(InputStream input) {
        try {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private record Result(Optional<String> config, List<ILoggingEvent> log) {
    }
}
