package io.github.kevinkowalczyk.adventara.questui.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardClaimQuery;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestMenuTexts;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.QuestTrackerService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class QuestMenuActionsTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();
    private static final QuestId QUEST = QuestId.of("gather_timber");

    private final QuestInteractionUseCase interactions = mock(QuestInteractionUseCase.class);
    private final QuestStatusQuery statuses = mock(QuestStatusQuery.class);
    private final RewardClaimQuery rewardClaims = mock(RewardClaimQuery.class);
    private final MenuFeedback feedback = mock(MenuFeedback.class);
    private final Player player = mock(Player.class);
    private final QuestMenuActions actions = new QuestMenuActions(interactions,
            mock(QuestTrackerService.class), statuses, mock(QuestCatalogQuery.class), rewardClaims, feedback);

    @Test
    void reportsAFailedClaimAndStillRefreshesTheMenu() {
        // Arrange
        when(player.getUniqueId()).thenReturn(PLAYER_ID);
        when(statuses.statusOf(PLAYER_ID, QUEST)).thenReturn(Optional.of(QuestStatus.READY));
        doThrow(new IllegalStateException("broken")).when(interactions).interact(PLAYER_ID, QUEST);
        Runnable refresh = mock(Runnable.class);

        // Act & Assert
        assertThatCode(() -> actions.interact(player, QUEST, refresh)).doesNotThrowAnyException();
        verify(feedback).error(player, QuestMenuTexts.NOT_CLAIMED.formatted(QUEST.value()));
        verify(refresh).run();
    }

    @Test
    void reportsSuccessWhenEveryRewardWasDelivered() {
        // Arrange
        completesOnInteraction();

        // Act
        actions.interact(player, QUEST, () -> { });

        // Assert
        verify(feedback).success(player, QuestMenuTexts.CLAIMED.formatted(QUEST.value()));
    }

    @Test
    void reportsOutstandingRewardsInsteadOfSuccess() {
        // Arrange
        completesOnInteraction();
        when(rewardClaims.hasUndeliveredRewards(PLAYER_ID, QUEST)).thenReturn(true);

        // Act
        actions.interact(player, QUEST, () -> { });

        // Assert
        verify(feedback).error(player, QuestMenuTexts.CLAIMED_PARTLY.formatted(QUEST.value()));
        verifyNoMoreInteractions(feedback);
    }

    private void completesOnInteraction() {
        when(player.getUniqueId()).thenReturn(PLAYER_ID);
        when(statuses.statusOf(PLAYER_ID, QUEST))
                .thenReturn(Optional.of(QuestStatus.READY), Optional.of(QuestStatus.COMPLETED));
    }
}
