package io.github.kevinkowalczyk.adventara.notification.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class ReadyQuestWelcomeServiceTest {

    private static final UUID PLAYER = UUID.fromString("34272542-9234-47e7-98cc-dd6050eb6612");
    private final PlayerDataReadinessQuery readiness = mock(PlayerDataReadinessQuery.class);
    private final QuestStatusQuery statuses = mock(QuestStatusQuery.class);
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

    @Nested
    class Summary {

        @ParameterizedTest
        @ValueSource(ints = {0, 1, 5})
        void summarizesReadyQuestsOnlyWhenRewardsAreWaiting(int count) {
            // Arrange
            when(statuses.keysWithStatus(PLAYER, QuestStatus.READY)).thenReturn(
                    IntStream.range(0, count).mapToObj(index -> QuestId.of("quest_" + index))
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

        @Test
        void suppressesTheSummaryWhenTheGenerationChangesDuringTheQuery() {
            // Arrange
            when(readiness.getReadiness(PLAYER)).thenReturn(
                    new PlayerDataReadiness(4, PlayerDataReadinessState.READY),
                    new PlayerDataReadiness(5, PlayerDataReadinessState.READY));
            when(statuses.keysWithStatus(PLAYER, QuestStatus.READY)).thenReturn(Set.of(QuestId.of("quest")));

            // Act
            service.welcome(PLAYER, 4);

            // Assert
            assertThat(submitted).isEmpty();
        }
    }

    @Nested
    class Readiness {

        @ParameterizedTest
        @EnumSource(value = PlayerDataReadinessState.class, names = "READY", mode = EnumSource.Mode.EXCLUDE)
        void neitherQueriesQuestsNorSendsForAnUnsuccessfulOrUnavailableLoad(PlayerDataReadinessState state) {
            // Arrange
            when(readiness.getReadiness(PLAYER)).thenReturn(new PlayerDataReadiness(4, state));

            // Act
            service.welcome(PLAYER, 4);

            // Assert
            verifyNoInteractions(statuses);
            assertThat(submitted).isEmpty();
        }

        @Test
        void announcesNothingFromAnOldGeneration() {
            // Act
            service.welcome(PLAYER, 3);

            // Assert
            verifyNoInteractions(statuses);
            assertThat(submitted).isEmpty();
        }
    }
}
