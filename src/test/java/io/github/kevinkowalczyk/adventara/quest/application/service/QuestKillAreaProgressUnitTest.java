package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.QuestProgressListener;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuestKillAreaProgressUnitTest {
    private final EventBus bus = new EventBus();
    private final InMemoryQuestLogRepository logs = new InMemoryQuestLogRepository();
    private final QuestCatalogQuery quests = mock(QuestCatalogQuery.class);
    private final QuestProgressService service = new QuestProgressService(
            logs, quests,
            new GreenrobotDomainEventPublisher(bus));
    private final QuestProgressListener listener = new QuestProgressListener(mock(DomainEventSubscriptions.class), service);

    @BeforeEach
    void setUp() {
        bus.register(listener);
    }

    @AfterEach
    void tearDown() {
        bus.unregister(listener);
    }

    @Nested
    class KillEvent {

        @ParameterizedTest
        @CsvSource({
                "world, 0, 0, 1",
                "world, 5, 5, 1",
                "world, 6, 6, 1",
                "world, 6, 8, 1",
                "world, 10, 0, 1",
                "world, -10, 0, 1",
                "world, 0, 10, 1",
                "world, 0, -10, 1",
                "world, 10.01, 0, 0",
                "world, -10.01, 0, 0",
                "world, 0, 10.01, 0",
                "world, 0, -10.01, 0",
                "world, 8, 8, 0",
                "other, 5, 5, 0"
        })
        void usesEnemyPositionAndChecksEachObjectiveIndependently(
                String world, double x, double z, int expected
        ) {
            // Arrange
            UUID player = UUID.randomUUID();
            var quest = Quest.builder()
                    .id(QuestId.of("first"))
                    .objectives(List.of(
                            scoped("village", EnemyKey.minecraft("zombie"), new QuestArea("world", 0, 0, 10)),
                            scoped("overlap", EnemyKey.minecraft("zombie"), new QuestArea("world", 0, 0, 10)),
                            scoped("completed", EnemyKey.minecraft("zombie"), new QuestArea("world", 0, 0, 10)),
                            scoped("forest", EnemyKey.minecraft("zombie"), new QuestArea("world", 25, 25, 5)),
                            scoped("archer", EnemyKey.minecraft("skeleton"), new QuestArea("world", 0, 0, 10)),
                            new EntityKillObjective(ObjectiveKey.of("anywhere"), "Any goblin", EnemyKey.minecraft("zombie"), 20)))
                    .build();
            var progress = new QuestProgress(new HashMap<>(Map.of(ObjectiveKey.of("completed"), 20)), new HashMap<>());
            var secondQuest = Quest.builder()
                    .id(QuestId.of("second"))
                    .objectives(List.of(
                            scoped("second", EnemyKey.minecraft("zombie"), new QuestArea("other", 0, 0, 10))))
                    .build();

            logs.store(QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(
                            QuestId.of("first"), QuestStatus.ACTIVE,
                            QuestId.of("second"), QuestStatus.ACTIVE)),
                    new PlayerQuestProgress(player, Map.of(QuestId.of("first"), progress)), List.of()));
            when(quests.getQuest(QuestId.of("first"))).thenReturn(Optional.of(quest));
            when(quests.getQuest(QuestId.of("second"))).thenReturn(Optional.of(secondQuest));

            // Act
            bus.post(new EntityKillEvent(player, EnemyKey.minecraft("zombie"),
                    new WorldPosition(world, x, z)));

            // Assert
            var log = logs.find(player).orElseThrow();
            assertThat(log.amountOf(QuestId.of("first"), ObjectiveKey.of("village"))).isEqualTo(expected);
            assertThat(log.amountOf(QuestId.of("first"), ObjectiveKey.of("overlap"))).isEqualTo(expected);
            assertThat(log.amountOf(QuestId.of("first"), ObjectiveKey.of("completed"))).isEqualTo(20);
            assertThat(log.amountOf(QuestId.of("first"), ObjectiveKey.of("forest"))).isZero();
            assertThat(log.amountOf(QuestId.of("first"), ObjectiveKey.of("archer"))).isZero();
            assertThat(log.amountOf(QuestId.of("first"), ObjectiveKey.of("anywhere"))).isEqualTo(1);
            assertThat(log.amountOf(QuestId.of("second"), ObjectiveKey.of("second")))
                    .isEqualTo(world.equals("other") ? 1 : 0);
        }
    }

    @Nested
    class Matches {

        @Test
        void keepsScopedObjectivesUnchangedWithoutPosition() {
            // Arrange
            var objective = scoped("village", EnemyKey.minecraft("zombie"),
                    new QuestArea("world", 0, 0, 10));
            var progress = new QuestProgress(new HashMap<>(), new HashMap<>());

            // Act
            boolean changed = objective.matches(EnemyKey.minecraft("zombie"), null);

            // Assert
            assertThat(changed).isFalse();
            assertThat(progress.getProgress(ObjectiveKey.of("village"))).isZero();
        }
    }

    private EntityKillObjective scoped(String objectiveKey, EnemyKey target, QuestArea area) {
        return new EntityKillObjective(ObjectiveKey.of(objectiveKey), objectiveKey, target, 20, Optional.of(area));
    }
}
