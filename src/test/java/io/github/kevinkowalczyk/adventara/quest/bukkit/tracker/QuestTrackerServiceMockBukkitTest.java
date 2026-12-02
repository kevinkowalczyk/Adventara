package io.github.kevinkowalczyk.adventara.quest.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.coalescing.PlayerTaskCoalescer;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.sidebar.GuidanceSidebarPreference;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignStateStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestProgressQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestStatusStore;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("MockBukkit: PlayerQuestTracker creates QuestSidebar; Objective.numberFormat is unimplemented")
class QuestTrackerServiceMockBukkitTest extends MockBukkitTestBase {

    @Test
    void earlyToggleDoesNotWritePinsAndPlayerLoadedRestoresTheirOrder() {
        var player = server.addPlayer();
        var pins = new QuestPinStorage();
        pins.save(player, List.of("second", "first"));
        var statuses = new InMemoryQuestStatusStore();
        for (String id : List.of("first", "second", "early")) {
            statuses.put(player.getUniqueId(), id, QuestStatus.ACTIVE);
        }
        var tracker = tracker(statuses, new AtomicInteger());
        var results = new ArrayList<TrackingResult>();
        tracker.toggleTracking(player.getUniqueId(), "early", results::add);
        server.getScheduler().performTicks(5);
        assertThat(results).containsExactly(TrackingResult.PINNED);
        assertThat(pins.load(player)).containsExactly("second", "first");
        tracker.playerLoaded(player.getUniqueId());
        server.getScheduler().performTicks(5);
        assertThat(tracker.trackedQuests(player.getUniqueId()).pinned())
                .containsExactlyInAnyOrder("early", "second", "first");
        assertThat(pins.load(player)).containsExactly("early", "second", "first");
        tracker.untrackQuest(player.getUniqueId(), "second");
        server.getScheduler().performTicks(5);
        assertThat(pins.load(player)).containsExactly("early", "first");
    }

    @Test
    void routeRefreshReusesGuidanceAndFullRefreshRecomputesIt() {
        var player = server.addPlayer();
        var calls = new AtomicInteger();
        var tracker = tracker(new InMemoryQuestStatusStore(), calls);
        tracker.playerLoaded(player.getUniqueId());
        server.getScheduler().performTicks(5);
        assertThat(calls).hasValue(1);
        tracker.requestRouteRefresh(player.getUniqueId());
        tracker.requestRouteRefresh(player.getUniqueId());
        server.getScheduler().performTicks(5);
        assertThat(calls).hasValue(1);
        tracker.requestSidebarRefresh(player.getUniqueId());
        server.getScheduler().performTicks(5);
        assertThat(calls).hasValue(2);
    }

    @Test
    void playerLoadedDiscardsUnknownAndCompletedPins() {
        var player = server.addPlayer();
        var pins = new QuestPinStorage();
        pins.save(player, List.of("unknown", "first", "second"));
        var statuses = new InMemoryQuestStatusStore();
        statuses.put(player.getUniqueId(), "first", QuestStatus.COMPLETED);
        statuses.put(player.getUniqueId(), "second", QuestStatus.READY);
        var tracker = tracker(statuses, new AtomicInteger());
        tracker.playerLoaded(player.getUniqueId());
        server.getScheduler().performTicks(5);
        assertThat(pins.load(player)).containsExactly("second");
        assertThat(tracker.trackedQuests(player.getUniqueId()).pinned())
                .containsExactly("second");
    }

    private QuestTrackerService tracker(InMemoryQuestStatusStore statuses, AtomicInteger calls) {
        var guidance = new InMemoryCampaignGuidanceQuery();
        return new QuestTrackerService(new InMemoryQuestProgressQuery(),
                new QuestStatusQueryService(statuses),
                InMemoryQuestDefinitions.catalogOf(List.of(
                        Quest.builder().id("first").name("First quest").build(),
                        Quest.builder().id("second").name("Second quest").build(),
                        Quest.builder().id("early").name("Early quest").build())),
                new CampaignStateQueryService(new InMemoryCampaignStateStore()),
                (playerId, campaignId) -> Optional.empty(), playerId -> {
                    calls.incrementAndGet();
                    return guidance.getGuidance(playerId);
                }, playerId -> Optional.empty(),
                new GuidanceSidebarPreference(new RecordingDomainEventPublisher()),
                new PlayerTaskCoalescer(plugin), new QuestPinStorage(), plugin);
    }
}
