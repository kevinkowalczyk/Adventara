package io.github.kevinkowalczyk.adventara.quest.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Pins the order in which quest events reach listeners on the real bus, for every lifecycle and
 * progress step a player can trigger. Notifications, the sidebar and achievements react to these
 * events, so their order is what players see.
 */
class QuestEventOrderIntegrationTest {

    private static final QuestId TIMBER = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;
    private static final QuestId SUPPLIES = QuestDefinitionFixtures.DELIVER_BARRICADE_SUPPLIES_QUEST_ID;
    private static final ObjectiveKey SUPPLIES_OBJECTIVE = ObjectiveKey.of("barricade_supplies");
    private static final int REQUIRED_LOGS = 12;
    private static final int HALF_OF_THE_LOGS = 6;

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);
    private final UUID player = UUID.randomUUID();
    private final EventRecorder recorder = new EventRecorder();

    @BeforeEach
    void setUp() {
        PlayerLogins.login(quests.logins, player);
        quests.eventBus.register(recorder);
    }

    @Nested
    class Activation {

        @Test
        void unlocksThenActivatesWithProgressAlreadyTrackedForActivationListeners() {
            // Act
            talkToTheMiner();

            // Assert
            assertThat(recorder.events).containsExactly(
                    "StatusUpdated gather_timber_for_the_watch UNLOCKED",
                    "Unlocked gather_timber_for_the_watch",
                    "StatusUpdated gather_timber_for_the_watch ACTIVE",
                    "Activated gather_timber_for_the_watch progress={oak_logs=0}");
        }
    }

    @Nested
    class ObjectiveProgress {

        @Test
        void publishesOneProgressUpdatePerCountedStep() {
            // Arrange
            talkToTheMiner();
            recorder.events.clear();

            // Act
            breakLogs(1);

            // Assert
            assertThat(recorder.events).containsExactly("ProgressUpdated gather_timber_for_the_watch");
        }

        @Test
        void publishesTheMilestoneBeforeTheProgressUpdate() {
            // Arrange
            talkToTheMiner();
            breakLogs(HALF_OF_THE_LOGS - 1);
            recorder.events.clear();

            // Act
            breakLogs(1);

            // Assert
            assertThat(recorder.events).containsExactly(
                    "Milestone gather_timber_for_the_watch oak_logs 6/12 HALF",
                    "ProgressUpdated gather_timber_for_the_watch");
        }
    }

    @Nested
    class Readiness {

        @Test
        void publishesMilestoneProgressAndReadinessWhenTheLastObjectiveIsDone() {
            // Arrange
            talkToTheMiner();
            breakLogs(REQUIRED_LOGS - 1);
            recorder.events.clear();

            // Act
            breakLogs(1);

            // Assert
            assertThat(recorder.events).containsExactly(
                    "Milestone gather_timber_for_the_watch oak_logs 12/12 DONE",
                    "ProgressUpdated gather_timber_for_the_watch",
                    "Ready gather_timber_for_the_watch",
                    "StatusUpdated gather_timber_for_the_watch READY");
            assertThat(quests.progress.progressOf(player, TIMBER)).isEmpty();
        }

        @Test
        void countsNothingOnceTheQuestIsReady() {
            // Arrange
            talkToTheMiner();
            breakLogs(REQUIRED_LOGS);
            recorder.events.clear();

            // Act
            breakLogs(1);

            // Assert
            assertThat(recorder.events).isEmpty();
        }
    }

    @Nested
    class Completion {

        @Test
        void completesThenUnlocksTheDependentQuest() {
            // Arrange
            talkToTheMiner();
            breakLogs(REQUIRED_LOGS);
            recorder.events.clear();

            // Act
            quests.eventBus.post(new QuestInteractionEvent(player, TIMBER));

            // Assert
            assertThat(recorder.events).containsExactly(
                    "StatusUpdated gather_timber_for_the_watch COMPLETED",
                    "Completed gather_timber_for_the_watch",
                    "StatusUpdated deliver_barricade_supplies UNLOCKED",
                    "Unlocked deliver_barricade_supplies");
        }
    }

    @Nested
    class Delivery {

        @Test
        void publishesMilestoneProgressAndReadinessForTheLastDelivery() {
            // Arrange
            activateTheSuppliesQuest();
            quests.progress.addDeliveryProgress(player, SUPPLIES, SUPPLIES_OBJECTIVE, HALF_OF_THE_LOGS);
            recorder.events.clear();

            // Act
            quests.progress.addDeliveryProgress(player, SUPPLIES, SUPPLIES_OBJECTIVE, REQUIRED_LOGS);

            // Assert
            assertThat(recorder.events).containsExactly(
                    "Milestone deliver_barricade_supplies barricade_supplies 12/12 DONE",
                    "ProgressUpdated deliver_barricade_supplies",
                    "Ready deliver_barricade_supplies",
                    "StatusUpdated deliver_barricade_supplies READY");
            assertThat(quests.progress.progressOf(player, SUPPLIES)).isEmpty();
        }

        @Test
        void publishesTheHalfMilestoneBeforeTheProgressUpdate() {
            // Arrange
            activateTheSuppliesQuest();
            recorder.events.clear();

            // Act
            quests.progress.addDeliveryProgress(player, SUPPLIES, SUPPLIES_OBJECTIVE, HALF_OF_THE_LOGS);

            // Assert
            assertThat(recorder.events).containsExactly(
                    "Milestone deliver_barricade_supplies barricade_supplies 6/12 HALF",
                    "ProgressUpdated deliver_barricade_supplies");
        }
    }

    private void talkToTheMiner() {
        quests.eventBus.post(new NpcInteractionEvent(player, TIMBER, NpcId.of("miner")));
    }

    private void breakLogs(int amount) {
        for (int i = 0; i < amount; i++) {
            quests.eventBus.post(new BlockBrokenEvent(
                    player, new BlockSource(BlockKey.minecraft("oak_log"), true, false)));
        }
    }

    private void activateTheSuppliesQuest() {
        talkToTheMiner();
        breakLogs(REQUIRED_LOGS);
        quests.eventBus.post(new QuestInteractionEvent(player, TIMBER));
        quests.eventBus.post(new QuestInteractionEvent(player, SUPPLIES));
    }

    /** Records quest events as short strings, in delivery order. */
    public final class EventRecorder {

        private final List<String> events = new ArrayList<>();

        @Subscribe
        public void onStatusUpdated(QuestStatusUpdatedEvent event) {
            events.add("StatusUpdated " + event.getQuestId().value() + " " + event.getNewStatus());
        }

        @Subscribe
        public void onUnlocked(QuestUnlockedEvent event) {
            events.add("Unlocked " + event.getQuestId().value());
        }

        @Subscribe
        public void onActivated(QuestActivatedEvent event) {
            events.add("Activated " + event.getQuestId().value()
                    + " progress=" + quests.progress.progressOf(player, event.getQuestId()));
        }

        @Subscribe
        public void onReady(QuestReadyEvent event) {
            events.add("Ready " + event.getQuestId().value());
        }

        @Subscribe
        public void onCompleted(QuestCompletedEvent event) {
            events.add("Completed " + event.getQuestId().value());
        }

        @Subscribe
        public void onProgressUpdated(ProgressUpdatedEvent event) {
            events.add("ProgressUpdated " + event.getQuestId().value());
        }

        @Subscribe
        public void onMilestone(ObjectiveProgressMilestoneEvent event) {
            events.add("Milestone " + event.getQuestId().value() + " " + event.getObjectiveKey().value()
                    + " " + event.getCurrentProgress() + "/" + event.getRequiredProgress()
                    + " " + event.getQuestProgressMileStone());
        }
    }
}
