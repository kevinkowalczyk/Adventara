package io.github.kevinkowalczyk.adventara.bukkit;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.wayfinding.WayfinderService;
import io.github.kevinkowalczyk.adventara.delivery.application.port.outbound.PlayerItemGateway;
import io.github.kevinkowalczyk.adventara.delivery.bukkit.adapter.BukkitPlayerItemGateway;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.QuestPinStorage;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.GuidanceSidebarPreference;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.EconomyRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.InventoryRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemTypeCatalog;
import io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter.BukkitEconomyRewardAdapter;
import io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter.BukkitInventoryRewardAdapter;
import io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter.BukkitRewardItemFactory;
import io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter.BukkitRewardItemTypeCatalog;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.DamageFeedbackService;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/** A focused adapter context avoids replacing the application integration-test configuration. */
class BukkitAdapterContextTest extends MockBukkitTestBase {

    @Test
    void springResolvesRealAdaptersToTheirPortsAgainstMockBukkit() {
        try (var context = new AnnotationConfigApplicationContext()) {
            // Arrange
            context.registerBean(JavaPlugin.class, () -> plugin);
            var events = new RecordingDomainEventPublisher();
            context.registerBean(DomainEventPublisher.class, () -> events);
            context.register(BukkitPlatformTaskScheduler.class, ActionbarArbiter.class,
                    WayfinderService.class, DamageFeedbackService.class, VaultHook.class,
                    BukkitPlayerItemGateway.class,
                    BukkitRewardItemFactory.class, BukkitInventoryRewardAdapter.class,
                    BukkitEconomyRewardAdapter.class, BukkitRewardItemTypeCatalog.class,
                    QuestPinStorage.class, GuidanceSidebarPreference.class);
            context.refresh();
            var player = server.addPlayer();
            var executions = new AtomicInteger();

            // Act
            boolean scheduled = context.getBean(PlatformTaskScheduler.class).executeForPlayer(
                    player.getUniqueId(), executions::incrementAndGet);
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(scheduled).isTrue();
            assertThat(executions).hasValue(1);

            // Act
            var bread = new ItemKey("minecraft:bread");
            boolean breadSupported = context.getBean(RewardItemTypeCatalog.class).supportsItem(bread);
            var grant = context.getBean(InventoryRewardPort.class).grantItems(player.getUniqueId(),
                    RewardItem.plain("bread", bread), 3);

            // Assert
            assertThat(breadSupported).isTrue();
            assertThat(grant.status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
            assertThat(context.getBean(PlayerItemGateway.class).count(player.getUniqueId(), bread))
                    .isEqualTo(3);
            assertThat(context.getBean(EconomyRewardPort.class).deposit(player.getUniqueId(), 10)
                    .status()).isEqualTo(RewardDeliveryStatus.ECONOMY_UNAVAILABLE);

            // Act
            context.getBean(QuestPinStorage.class).save(player, List.of(QuestId.of("quest")));
            context.getBean(GuidanceSidebarPreference.class).setEnabled(player, false);

            // Assert
            assertThat(context.getBean(QuestPinStorage.class).load(player)).containsExactly(QuestId.of("quest"));
            assertThat(events.events()).hasSize(1);
            assertThat(context.getBean(DamageFeedbackService.class)).isNotNull();
            assertThat(context.getBean(WayfinderService.class).status(player.getUniqueId())).isEmpty();
        }
    }
}
