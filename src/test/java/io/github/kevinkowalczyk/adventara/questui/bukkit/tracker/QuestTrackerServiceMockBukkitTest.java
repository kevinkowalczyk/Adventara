package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.GuidanceSidebarPreference;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestProgressQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@Disabled("MockBukkit: PlayerQuestTracker creates QuestSidebar; Objective.numberFormat is unimplemented")
class QuestTrackerServiceMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class ToggleTracking {

        @Test
        void earlyToggleDoesNotWritePinsAndPlayerLoadedRestoresTheirOrder() {
            // Arrange
            var player = server.addPlayer();
            var pins = new QuestPinStorage();
            pins.save(player, List.of(QuestId.of("second"), QuestId.of("first")));
            var statuses = new InMemoryQuestLogRepository();
            for (String id : List.of("first", "second", "early")) {
                statuses.put(player.getUniqueId(), QuestId.of(id), QuestStatus.ACTIVE);
            }
            var tracker = tracker(statuses, new AtomicInteger());
            var results = new ArrayList<TrackingResult>();

            // Act
            tracker.toggleTracking(player.getUniqueId(), QuestId.of("early"), results::add);
            server.getScheduler().performTicks(5);

            // Assert
            assertThat(results).containsExactly(TrackingResult.PINNED);
            assertThat(pins.load(player)).containsExactly(QuestId.of("second"), QuestId.of("first"));

            // Act
            tracker.playerLoaded(player.getUniqueId());
            server.getScheduler().performTicks(5);

            // Assert
            assertThat(tracker.trackedQuests(player.getUniqueId()).pinned())
                    .containsExactlyInAnyOrder(QuestId.of("early"), QuestId.of("second"), QuestId.of("first"));
            assertThat(pins.load(player)).containsExactly(QuestId.of("early"), QuestId.of("second"), QuestId.of("first"));

            // Act
            tracker.untrackQuest(player.getUniqueId(), QuestId.of("second"));
            server.getScheduler().performTicks(5);

            // Assert
            assertThat(pins.load(player)).containsExactly(QuestId.of("early"), QuestId.of("first"));
        }
    }

    @Nested
    class RouteRefresh {

        @Test
        void reusesGuidanceForRouteRefreshAndRecomputesItOnFullRefresh() {
            // Arrange
            var player = server.addPlayer();
            var calls = new AtomicInteger();
            var tracker = tracker(new InMemoryQuestLogRepository(), calls);
            tracker.playerLoaded(player.getUniqueId());
            server.getScheduler().performTicks(5);

            // Assert
            assertThat(calls).hasValue(1);

            // Act
            tracker.requestRouteRefresh(player.getUniqueId());
            tracker.requestRouteRefresh(player.getUniqueId());
            server.getScheduler().performTicks(5);

            // Assert
            assertThat(calls).hasValue(1);

            // Act
            tracker.requestSidebarRefresh(player.getUniqueId());
            server.getScheduler().performTicks(5);

            // Assert
            assertThat(calls).hasValue(2);
        }
    }

    @Nested
    class PlayerLoaded {

        @Test
        void discardsUnknownAndCompletedPins() {
            // Arrange
            var player = server.addPlayer();
            var pins = new QuestPinStorage();
            pins.save(player, List.of(QuestId.of("unknown"), QuestId.of("first"), QuestId.of("second")));
            var statuses = new InMemoryQuestLogRepository();
            statuses.put(player.getUniqueId(), QuestId.of("first"), QuestStatus.COMPLETED);
            statuses.put(player.getUniqueId(), QuestId.of("second"), QuestStatus.READY);
            var tracker = tracker(statuses, new AtomicInteger());

            // Act
            tracker.playerLoaded(player.getUniqueId());
            server.getScheduler().performTicks(5);

            // Assert
            assertThat(pins.load(player)).containsExactly(QuestId.of("second"));
            assertThat(tracker.trackedQuests(player.getUniqueId()).pinned())
                    .containsExactly(QuestId.of("second"));
        }
    }

    private QuestTrackerService tracker(InMemoryQuestLogRepository statuses, AtomicInteger calls) {
        var guidance = new InMemoryCampaignGuidanceQuery();
        return new QuestTrackerService(new InMemoryQuestProgressQuery(),
                new QuestStatusQueryService(statuses),
                InMemoryQuestDefinitions.catalogOf(List.of(
                        Quest.builder().id(QuestId.of("first")).name("First quest").build(),
                        Quest.builder().id(QuestId.of("second")).name("Second quest").build(),
                        Quest.builder().id(QuestId.of("early")).name("Early quest").build())),
                new CampaignStateQueryService(new InMemoryCampaignLogRepository()),
                (playerId, campaignId) -> Optional.empty(), playerId -> {
                    calls.incrementAndGet();
                    return guidance.getGuidance(playerId);
                }, playerId -> Optional.empty(),
                new GuidanceSidebarPreference(new RecordingDomainEventPublisher()),
                new PlayerTaskCoalescer(plugin), new QuestPinStorage(), plugin);
    }
}
