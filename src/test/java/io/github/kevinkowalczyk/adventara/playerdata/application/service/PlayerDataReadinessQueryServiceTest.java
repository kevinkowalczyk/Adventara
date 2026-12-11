package io.github.kevinkowalczyk.adventara.playerdata.application.service;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.READY;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.UNAVAILABLE;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerDataReadinessQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final PlayerDataReadinessQueryService query =
            new PlayerDataReadinessQueryService(lifecycle.coordinator);

    @Nested
    class GetReadiness {

        @Test
        void isLoadingAfterPreLogin() {
            // Arrange
            lifecycle.loadedLogin(player);
            long generation = lifecycle.coordinator.getReadiness(player).generation();

            // Act
            PlayerDataReadiness readiness = query.getReadiness(player);

            // Assert
            assertThat(readiness).isEqualTo(new PlayerDataReadiness(generation, LOADING));
        }

        @Test
        void isReadyAfterJoinAndUnlock() {
            // Arrange
            var login = lifecycle.onlinePlayer(player);

            // Act
            PlayerDataReadiness readiness = query.getReadiness(player);

            // Assert
            assertThat(readiness).isEqualTo(new PlayerDataReadiness(login.generation(), READY));
        }

        @Test
        void isUnavailableForAnUnknownPlayer() {
            // Act
            PlayerDataReadiness readiness = query.getReadiness(player);

            // Assert
            assertThat(readiness).isEqualTo(new PlayerDataReadiness(0, UNAVAILABLE));
        }
    }
}
