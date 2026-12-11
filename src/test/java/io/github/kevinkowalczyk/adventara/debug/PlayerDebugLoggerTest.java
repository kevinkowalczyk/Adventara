package io.github.kevinkowalczyk.adventara.debug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerDebugLoggerTest {

    private static final UUID PLAYER_ID = UUID.fromString("a8b5f40f-4a5a-431d-bc70-ef6b4ed941c0");
    private static final UUID OTHER_PLAYER_ID = UUID.fromString("bb9b5370-8b0c-485c-b217-2f7a5141843d");

    private PlayerDebugLogger logger;

    @BeforeEach
    void setUp() {
        logger = new PlayerDebugLogger(mock(DomainEventSubscriptions.class));
    }

    @Nested
    class IsEnabled {

        @Test
        void isDisabledByDefault() {
            // Act
            boolean enabled = logger.isEnabled(PLAYER_ID);

            // Assert
            assertThat(enabled)
                    .as("debug logging should be disabled until an administrator selects a mode")
                    .isFalse();
        }

        @Test
        void onlyEnablesSelectedPlayersInSelectedMode() {
            // Arrange
            logger.setMode(PlayerLoggingMode.SELECTED);
            logger.enable(PLAYER_ID);

            // Act
            boolean selectedPlayerEnabled = logger.isEnabled(PLAYER_ID);
            boolean otherPlayerEnabled = logger.isEnabled(OTHER_PLAYER_ID);

            // Assert
            assertThat(selectedPlayerEnabled)
                    .as("an explicitly selected player should receive debug logging")
                    .isTrue();
            assertThat(otherPlayerEnabled)
                    .as("a player that was not selected should not receive debug logging")
                    .isFalse();
        }

        @Test
        void disablesAPlayerAfterRemoval() {
            // Arrange
            logger.setMode(PlayerLoggingMode.SELECTED);
            logger.enable(PLAYER_ID);

            // Act
            logger.disable(PLAYER_ID);

            // Assert
            assertThat(logger.isEnabled(PLAYER_ID))
                    .as("a removed player should no longer receive debug logging")
                    .isFalse();
        }

        @Test
        void enablesEveryPlayerInAllMode() {
            // Arrange
            logger.setMode(PlayerLoggingMode.ALL);

            // Act
            boolean enabled = logger.isEnabled(OTHER_PLAYER_ID);

            // Assert
            assertThat(enabled)
                    .as("all mode should enable debug logging for every player")
                    .isTrue();
        }
    }
}
