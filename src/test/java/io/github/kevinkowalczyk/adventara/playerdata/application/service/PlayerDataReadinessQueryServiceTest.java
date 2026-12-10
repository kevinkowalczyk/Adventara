package io.github.kevinkowalczyk.adventara.playerdata.application.service;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.READY;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.UNAVAILABLE;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerDataReadinessQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final PlayerDataReadinessQueryService query =
            new PlayerDataReadinessQueryService(lifecycle.coordinator);

    @Test
    void getReadiness_ShouldBeLoading_AfterPreLogin() {
        lifecycle.loadedLogin(player);
        long generation = lifecycle.coordinator.getReadiness(player).generation();

        assertThat(query.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(generation, LOADING));
    }

    @Test
    void getReadiness_ShouldBeReady_AfterJoinAndUnlock() {
        var login = lifecycle.onlinePlayer(player);

        assertThat(query.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(login.generation(), READY));
    }

    @Test
    void getReadiness_ShouldBeUnavailable_ForAnUnknownPlayer() {
        assertThat(query.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(0, UNAVAILABLE));
    }
}
