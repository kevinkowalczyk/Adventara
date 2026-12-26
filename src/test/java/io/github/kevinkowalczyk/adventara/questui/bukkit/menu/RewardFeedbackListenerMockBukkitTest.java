package io.github.kevinkowalczyk.adventara.questui.bukkit.menu;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.quest.domain.events.reward.RewardDeliveryFinishedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestMenuTexts;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.QueuedPlayerTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class RewardFeedbackListenerMockBukkitTest extends MockBukkitTestBase {

    private static final QuestId QUEST = QuestId.of("gather_timber");

    private final QueuedPlayerTaskScheduler scheduler = new QueuedPlayerTaskScheduler();
    private final MenuFeedback feedback = mock(MenuFeedback.class);
    private final RewardFeedbackListener listener = new RewardFeedbackListener(
            new RecordingDomainEventSubscriptions(), scheduler,
            new QuestDisplayNameResolver(InMemoryQuestDefinitions.catalogOf(
                    List.of(Quest.builder().id(QUEST).name("Gather Timber").build()))),
            feedback);
    private PlayerMock player;

    @BeforeEach
    void addPlayer() {
        player = server.addPlayer();
    }

    @Nested
    class OnRewardDeliveryFinished {

        @Test
        void confirmsTheRewardsInThePlayerContext() {
            // Arrange
            listener.onRewardDeliveryFinished(new RewardDeliveryFinishedEvent(player.getUniqueId(), QUEST, true));
            verifyNoInteractions(feedback);

            // Act
            scheduler.runPlayerTasks();

            // Assert
            verify(feedback).success(player, QuestMenuTexts.CLAIMED.formatted("Gather Timber"));
        }

        @Test
        void saysWhenARewardIsStillOutstanding() {
            // Act
            listener.onRewardDeliveryFinished(new RewardDeliveryFinishedEvent(player.getUniqueId(), QUEST, false));
            scheduler.runPlayerTasks();

            // Assert
            verify(feedback).error(player, QuestMenuTexts.CLAIMED_PARTLY.formatted("Gather Timber"));
        }

        @Test
        void ignoresAPlayerWhoLeft() {
            // Act
            listener.onRewardDeliveryFinished(new RewardDeliveryFinishedEvent(UUID.randomUUID(), QUEST, true));
            scheduler.runPlayerTasks();

            // Assert
            verifyNoInteractions(feedback);
        }
    }
}
