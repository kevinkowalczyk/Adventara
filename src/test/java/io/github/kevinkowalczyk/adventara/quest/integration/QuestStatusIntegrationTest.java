package io.github.kevinkowalczyk.adventara.quest.integration;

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

/** Player quest statuses through the real lifecycle, event bus and player login, no Spring. */
class QuestStatusIntegrationTest {

    private static final QuestId FIRST_QUEST = QuestId.of("TestQuest-1");
    private static final QuestId DEPENDENT_QUEST = QuestId.of("TestQuest-2");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestServicesFixture quests = QuestServicesFixture.topLevelQuests(database);
    private final UUID player = UUID.randomUUID();

    @Nested
    class InitialStatuses {

        @Test
        void playerStartsWithTheUnlockedFirstQuestAndTheLockedDependentQuest() {
            // Arrange
            PlayerLogins.login(quests.logins, player);

            // Act
            var firstStatus = quests.statusQuery.statusOf(player, FIRST_QUEST);
            var dependentStatus = quests.statusQuery.statusOf(player, DEPENDENT_QUEST);

            // Assert
            assertThat(firstStatus).contains(QuestStatus.UNLOCKED);
            assertThat(dependentStatus).contains(QuestStatus.LOCKED);
        }
    }

    @Nested
    class Interaction {

        @Test
        void playerCanAcceptAnUnlockedQuest() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.UNLOCKED);

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.ACTIVE);
        }

        @Test
        void playerCannotAcceptALockedQuest() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            assertThat(quests.statusQuery.statusOf(player, DEPENDENT_QUEST)).contains(QuestStatus.LOCKED);

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, DEPENDENT_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, DEPENDENT_QUEST)).contains(QuestStatus.LOCKED);
        }

        @Test
        void playerCanCompleteAReadyQuestOnTheSecondInteraction() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));
            completeTheObjectivesOfFirstQuest();

            // Act: click again to submit
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.COMPLETED);
        }

        @Test
        void completingTheFirstQuestUnlocksTheDependentQuest() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));
            completeTheObjectivesOfFirstQuest();

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.COMPLETED);
            assertThat(quests.statusQuery.statusOf(player, DEPENDENT_QUEST)).contains(QuestStatus.UNLOCKED);
        }
    }

    @Nested
    class Readiness {

        @Test
        void completedRequirementsSetTheActiveQuestToReady() {
            // Arrange
            PlayerLogins.login(quests.logins, player);
            quests.eventBus.post(new QuestInteractionEvent(player, FIRST_QUEST));
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.ACTIVE);

            // Act
            completeTheObjectivesOfFirstQuest();

            // Assert
            assertThat(quests.statusQuery.statusOf(player, FIRST_QUEST)).contains(QuestStatus.READY);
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
