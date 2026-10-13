package de.htwsaar.stl.adventara.bukkit;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.bukkit.actionbar.ActionbarArbiter;
import de.htwsaar.stl.adventara.bukkit.wayfinding.WayfinderService;
import de.htwsaar.stl.adventara.delivery.application.port.PlayerItemGateway;
import de.htwsaar.stl.adventara.delivery.bukkit.adapter.BukkitPlayerItemGateway;
import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.QuestPinStorage;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.sidebar.GuidanceSidebarPreference;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import de.htwsaar.stl.adventara.quest.rewards.application.port.EconomyRewardPort;
import de.htwsaar.stl.adventara.quest.rewards.application.port.InventoryRewardPort;
import de.htwsaar.stl.adventara.quest.rewards.application.port.RewardItemTypeCatalog;
import de.htwsaar.stl.adventara.quest.rewards.bukkit.adapter.BukkitEconomyRewardAdapter;
import de.htwsaar.stl.adventara.quest.rewards.bukkit.adapter.BukkitInventoryRewardAdapter;
import de.htwsaar.stl.adventara.quest.rewards.bukkit.adapter.BukkitRewardItemFactory;
import de.htwsaar.stl.adventara.quest.rewards.bukkit.adapter.BukkitRewardItemTypeCatalog;
import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItem;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.skills.bukkit.registries.entity.DamageFeedbackService;
import de.htwsaar.stl.adventara.testsupport.RecordingDomainEventPublisher;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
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
            assertThat(context.getBean(PlatformTaskScheduler.class).executeForPlayer(
                    player.getUniqueId(), executions::incrementAndGet)).isTrue();
            server.getScheduler().performTicks(1);
            assertThat(executions).hasValue(1);
            var bread = new ItemKey("minecraft:bread");
            assertThat(context.getBean(RewardItemTypeCatalog.class).supportsItem(bread)).isTrue();
            assertThat(context.getBean(InventoryRewardPort.class).grantItems(player.getUniqueId(),
                    RewardItem.plain("bread", bread), 3).status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
            assertThat(context.getBean(PlayerItemGateway.class).count(player.getUniqueId(), bread))
                    .isEqualTo(3);
            assertThat(context.getBean(EconomyRewardPort.class).deposit(player.getUniqueId(), 10)
                    .status()).isEqualTo(RewardDeliveryStatus.ECONOMY_UNAVAILABLE);
            context.getBean(QuestPinStorage.class).save(player, List.of("quest"));
            assertThat(context.getBean(QuestPinStorage.class).load(player)).containsExactly("quest");
            context.getBean(GuidanceSidebarPreference.class).setEnabled(player, false);
            assertThat(events.events()).hasSize(1);
            assertThat(context.getBean(DamageFeedbackService.class)).isNotNull();
            assertThat(context.getBean(WayfinderService.class).status(player.getUniqueId())).isEmpty();
        }
    }
}
