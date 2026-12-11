package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.testsupport.QuestStatusSetup;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Quest status transitions driven by domain events on the real bus, with no Spring. */
class QuestLifecycleServiceIntegrationTest {

    private static final QuestId FIRST_QUEST = QuestId.of("TestQuest-1");
    private static final QuestId DEPENDENT_QUEST = QuestId.of("TestQuest-2");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestServicesFixture quests = QuestServicesFixture.topLevelQuests(database);
    private final UUID player = UUID.randomUUID();

    @Nested
    class ObjectiveCompletion {

        @Test
        void completingTheObjectivesMovesAnActiveQuestToReady() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            quests.statusAdministration.forceStatus(player, FIRST_QUEST, QuestStatus.ACTIVE);

            // Act
            completeTheObjectivesOfFirstQuest();

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.READY);
        }
    }

    @Nested
    class InteractionEvent {

        @Test
        void activatesAnUnlockedQuest() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            QuestStatusSetup.put(quests.statusStore, player, FIRST_QUEST, QuestStatus.UNLOCKED);

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.ACTIVE);
        }

        @Test
        void completesAReadyQuest() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            QuestStatusSetup.put(quests.statusStore, player, FIRST_QUEST, QuestStatus.READY);

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.COMPLETED);
        }

        @Test
        void doesNothingForALockedQuest() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            QuestStatusSetup.put(quests.statusStore, player, FIRST_QUEST, QuestStatus.LOCKED);

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.LOCKED);
        }

        @Test
        void doesNothingForAnActiveQuest() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            QuestStatusSetup.put(quests.statusStore, player, FIRST_QUEST, QuestStatus.ACTIVE);

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.ACTIVE);
        }

        @Test
        void completesAReadyQuestAndUnlocksTheRequiredDependentQuests() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            QuestStatusSetup.put(quests.statusStore, player, FIRST_QUEST, QuestStatus.READY);

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.COMPLETED);
            assertThat(quests.statusQuery.statusOf(player, DEPENDENT_QUEST)).contains(QuestStatus.UNLOCKED);
        }

        @Test
        void doesNotUnlockTheDependentQuestsWhenTheQuestIsNotCompleted() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            QuestStatusSetup.put(quests.statusStore, player, FIRST_QUEST, QuestStatus.ACTIVE);

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(quests.statusQuery.statusOf(player, DEPENDENT_QUEST)).contains(QuestStatus.LOCKED);
        }
    }

    /** Breaks the blocks that complete the objectives of TestQuest-1: ten logs and twenty stone. */
    private void completeTheObjectivesOfFirstQuest() {
        BlockSource log = new BlockSource(BlockKey.minecraft("oak_log"), Set.of(new BlockTagKey("minecraft:logs")));
        BlockSource stone = new BlockSource(BlockKey.minecraft("stone"), Set.of());
        for (int i = 0; i < 10; i++) {
            quests.eventBus.post(new BlockBrokenEvent(player, log));
        }
        for (int i = 0; i < 20; i++) {
            quests.eventBus.post(new BlockBrokenEvent(player, stone));
        }
    }
}
