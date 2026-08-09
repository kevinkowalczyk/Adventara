package de.htwsaar.stl.questplugin.progress.service.integration;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.questplugin.events.progress.EntityKillEvent;
import de.htwsaar.stl.questplugin.events.status.QuestInteractionEvent;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestProgressServiceIntegrationTest {

    @Autowired
    QuestProgressService questProgressService;

    @Autowired
    QuestStatusService questStatusService;

    @Autowired
    EventBus eventBus;

    private UUID createActiveQuestPlayer() {
        UUID player = UUID.randomUUID();

        eventBus.post(new PlayerJoinedEvent(player));
        eventBus.post(new QuestInteractionEvent(player, "TestQuest-1"));

        return player;
    }

    private void progress(UUID player, QuestTargetType type, int amount) {
        for (int i = 0; i < amount; i++) {
            eventBus.post(new EntityKillEvent(player, Optional.of(type), Optional.empty()));
        }
    }

    @Test
    public void createProgress_ShouldCreateProgress_WithZeroProgress() {
        UUID player = UUID.randomUUID();

        questProgressService.createProgress(player, "TestQuest-1");

        assertThat(questProgressService.getProgress(player, "TestQuest-1"))
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of(
                                "Farm Wood.", 0,
                                "Farm Stone.", 0
                        )
                );
    }

    @Test
    public void createProgress_ShouldCreateProgress_FromQuestInteractionEvent() {
        UUID player = createActiveQuestPlayer();

        assertThat(questProgressService.getProgress(player, "TestQuest-1"))
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of(
                                "Farm Wood.", 0,
                                "Farm Stone.", 0
                        )
                );
    }
    @Test
    public void handleProgress_ShouldIncreaseProgress_ForSpecifiedTarget() {
        UUID player = createActiveQuestPlayer();

        eventBus.post(new BlockBrokenEvent(player, Optional.of(QuestTargetType.WOOD), Optional.empty()));

        assertThat(questProgressService.getProgress(player, "TestQuest-1"))
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of(
                                "Farm Wood.", 1,
                                "Farm Stone.", 0
                        )
                );
    }

    @Test
    public void quest_ShouldBecomeReady_AndDeletedFromProgress_WhenAllObjectivesAreCompleted() {
        UUID player = createActiveQuestPlayer();

        progress(player, QuestTargetType.WOOD, 10);
        progress(player, QuestTargetType.STONE, 20);

        assertThat(questProgressService.getProgress(player, "TestQuest-1"))
                .isEmpty();

        QuestStatus questStatus = questStatusService.getQuestStatus(player, "TestQuest-1");
        assertThat(questStatus).isEqualTo(QuestStatus.READY);
    }

    @Test
    public void quest_ShouldSendHalfProgress_WhenObjectiveReachesHalf() {
        UUID player = createActiveQuestPlayer();

        progress(player, QuestTargetType.WOOD, 5);

        QuestProgress questProgress =
                questProgressService.getTracker(player, "TestQuest-1");

        assertThat(
                questProgress.hasReachedMilestone(
                        "Farm Wood.",
                        QuestProgressMileStone.HALF
                )
        ).isTrue();
    }

    @Test
    public void quest_ShouldNotBecomeReady_WhenNotAllObjectivesAreCompleted() {
        UUID player = createActiveQuestPlayer();

        // Only 'Wood' is done, 'Stone' is still in Progress.
        progress(player, QuestTargetType.WOOD, 10);

        QuestStatus questStatus = questStatusService.getQuestStatus(player, "TestQuest-1");
        assertThat(questStatus).isEqualTo(QuestStatus.ACTIVE);
    }

    @Test
    void progress_ShouldNotBeTracked_WhenQuestIsNotActive() {
        UUID player = UUID.randomUUID();

        eventBus.post(new BlockBrokenEvent(player, Optional.of(QuestTargetType.WOOD), Optional.empty()));

        assertThat(questProgressService.getProgress(player, "TestQuest-1"))
                .isEmpty();
    }
}