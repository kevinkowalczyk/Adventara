package de.htwsaar.stl.adventara.playerdata.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadiness;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadinessState;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerDataReadinessQueryServiceTest {

    @Test
    void getReadiness_ShouldExposeCurrentCoordinatorStateWithoutChangingIt() {
        // Arrange
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
        var session = coordinator.beginSession(player);
        PlayerDataReadinessQueryService query = new PlayerDataReadinessQueryService(coordinator);

        // Act
        PlayerDataReadiness loading = query.getReadiness(player);
        coordinator.applyLoadedData(session, () -> { });
        coordinator.completePostLoad(session, () -> { });
        PlayerDataReadiness ready = query.getReadiness(player);

        // Assert
        assertThat(loading)
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.LOADING));
        assertThat(ready)
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.READY));
        assertThat(query.getReadiness(UUID.randomUUID()).state())
                .isEqualTo(PlayerDataReadinessState.UNAVAILABLE);
    }
}
