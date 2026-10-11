package de.htwsaar.stl.adventara.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.notification.application.model.Notification;
import de.htwsaar.stl.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadiness;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadinessState;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class ReadyQuestWelcomeServiceTest {

    private static final UUID PLAYER = UUID.fromString("34272542-9234-47e7-98cc-dd6050eb6612");
    private final PlayerDataReadinessQuery readiness = mock(PlayerDataReadinessQuery.class);
    private final QuestStatusService statuses = mock(QuestStatusService.class);
    private final List<Notification> submitted = new ArrayList<>();
    private final ReadyQuestWelcomeService service = new ReadyQuestWelcomeService(
            readiness, statuses, (player, notification) -> {
                assertThat(player).isEqualTo(PLAYER);
                submitted.add(notification);
            });

    @BeforeEach
    void setUp() {
        when(readiness.getReadiness(PLAYER)).thenReturn(
                new PlayerDataReadiness(4, PlayerDataReadinessState.READY));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 5})
    void welcome_ShouldSummarizeReadyQuestsOnlyWhenRewardsAreWaiting(int count) {
        // Arrange
        when(statuses.getQuestsWithStatus(PLAYER, QuestStatus.READY)).thenReturn(
                IntStream.range(0, count).mapToObj(index -> "quest_" + index)
                        .collect(Collectors.toSet()));

        // Act
        service.welcome(PLAYER, 4);

        // Assert
        if (count == 0) {
            assertThat(submitted).isEmpty();
        } else {
            assertThat(submitted).containsExactly(new Notification.ReadyQuestsWelcome(count));
        }
    }

    @ParameterizedTest
    @EnumSource(value = PlayerDataReadinessState.class, names = "READY", mode = EnumSource.Mode.EXCLUDE)
    void unsuccessfulOrUnavailableLoad_ShouldNotQueryQuestsOrSend(PlayerDataReadinessState state) {
        // Arrange
        when(readiness.getReadiness(PLAYER)).thenReturn(new PlayerDataReadiness(4, state));

        // Act
        service.welcome(PLAYER, 4);

        // Assert
        verifyNoInteractions(statuses);
        assertThat(submitted).isEmpty();
    }

    @Test
    void oldGeneration_ShouldNotAnnounceQuestsFromTheNewLogin() {
        // Act
        service.welcome(PLAYER, 3);

        // Assert
        verifyNoInteractions(statuses);
        assertThat(submitted).isEmpty();
    }

    @Test
    void generationChangingDuringTheQuery_ShouldSuppressTheSummary() {
        // Arrange
        when(readiness.getReadiness(PLAYER)).thenReturn(
                new PlayerDataReadiness(4, PlayerDataReadinessState.READY),
                new PlayerDataReadiness(5, PlayerDataReadinessState.READY));
        when(statuses.getQuestsWithStatus(PLAYER, QuestStatus.READY)).thenReturn(Set.of("quest"));

        // Act
        service.welcome(PLAYER, 4);

        // Assert
        assertThat(submitted).isEmpty();
    }
}
