package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParserYamlImpl;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RewardsLoaderYamlImplTest {

    @TempDir
    Path dataFolder;

    @Nested
    class Load {

        @Test
        void returnsNoRewardsForAMissingFile() throws IOException {
            // Act
            RewardFileConfig config = loader().load();

            // Assert
            assertThat(config.getRewards()).isNull();
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "# nothing here yet", "rewards:", "rewards: {}"})
        void returnsNoRewardsForAFileWithoutDefinitions(String content) throws IOException {
            // Arrange
            write(content);

            // Act
            RewardFileConfig config = loader().load();

            // Assert
            assertThat(config.getRewards()).isNull();
        }

        @Test
        void readsTheConfiguredRewards() throws IOException {
            // Arrange
            write("rewards:\n  loaf:\n    item: minecraft:bread\n");

            // Act
            RewardFileConfig config = loader().load();

            // Assert
            assertThat(config.getRewards()).containsOnlyKeys("loaf");
        }

        @Test
        void failsForBrokenYaml() throws IOException {
            // Arrange
            write("rewards: [unclosed");

            // Act
            Throwable thrown = catchThrowable(() -> loader().load());

            // Assert
            assertThat(thrown).isInstanceOf(DefinitionParseException.class).hasMessageContaining("rewards.yml");
        }
    }

    private RewardsLoader loader() {
        return new RewardsLoaderYamlImpl(new RewardsParserYamlImpl(), new RewardsFile(dataFolder.resolve("rewards.yml")));
    }

    private void write(String content) throws IOException {
        Files.writeString(dataFolder.resolve("rewards.yml"), content);
    }
}
