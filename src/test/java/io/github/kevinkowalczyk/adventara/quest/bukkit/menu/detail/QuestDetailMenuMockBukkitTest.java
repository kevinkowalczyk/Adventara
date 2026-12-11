package io.github.kevinkowalczyk.adventara.quest.bukkit.menu.detail;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import io.github.kevinkowalczyk.adventara.delivery.domain.ItemKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItemEnchantment;
import io.github.kevinkowalczyk.adventara.shared.domain.events.GuidanceDisplayStatusChangedEvent;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.QuestMenuMockBukkitFixture;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class QuestDetailMenuMockBukkitTest extends MockBukkitTestBase {

    private static final RewardItem EXCALIBUR = new RewardItem(
            "excalibur",
            new ItemKey("minecraft:netherite_sword"),
            Optional.of("Excalibur"),
            List.of(new RewardItemEnchantment("minecraft:sharpness", 3)));

    @Nested
    class Details {

        @Test
        void rendersRealRewardNameAndGlintAndPrimaryClaimClickPublishesQuestInteraction() {
            // Arrange
            PlayerMock player = server.addPlayer("QuestViewer");
            Quest quest = Quest.builder()
                    .id(QuestId.of("deliver_logs"))
                    .name("Deliver Logs")
                    .description("Help the village.")
                    .method(Availability.DEFAULT)
                    .questType(QuestType.FARMING)
                    .objectives(List.of(new BlockObjective(
                            ObjectiveKey.of("logs"), "Chop the logs", BlockKey.minecraft("oak_log"), 3)))
                    .rewards(List.of(new ItemReward("excalibur", 1)))
                    .requirements(List.of(new TalkToNpcRequirement(NpcId.of("elin"))))
                    .build();
            QuestMenuMockBukkitFixture fixture = new QuestMenuMockBukkitFixture(plugin, List.of(quest));
            fixture.registerMenuClickListener(server, plugin);
            fixture.rewardItems.put(EXCALIBUR);
            fixture.npcs.put(npc("elin", "Elin"));
            fixture.questStatusStore.put(player.getUniqueId(), quest.id(), QuestStatus.READY);
            fixture.progress.put(player.getUniqueId(), quest.id(), Map.of("logs", 3));
            QuestDetailMenu menu = menu(player, quest, fixture);

            // Act
            menu.open(player);

            // Assert
            assertThat(plainName(openTop(player).getItem(10))).contains("Deliver Logs");
            assertThat(plainName(openTop(player).getItem(18))).contains("Objectives");
            assertThat(plainName(openTop(player).getItem(22))).contains("Chop the logs");
            assertThat(openTop(player).getItem(31).getType()).isEqualTo(Material.NETHERITE_SWORD);
            assertThat(plainName(openTop(player).getItem(31))).contains("Excalibur");
            assertThat(openTop(player).getItem(31).getItemMeta()
                    .getEnchantmentGlintOverride()).isTrue();
            assertThat(plainName(openTop(player).getItem(40))).contains("Elin");
            assertThat(plainName(openTop(player).getItem(49))).contains("Claim rewards");

            // Act
            dispatchClick(player, 49, ClickType.LEFT, 2);

            // Assert
            assertThat(fixture.events.eventsOf(QuestInteractionEvent.class))
                    .extracting(QuestInteractionEvent::getQuestId)
                    .containsExactly(QuestId.of("deliver_logs"));
        }
    }

    @Nested
    class ShowTheWay {

        @Test
        void startsRouteForTheFirstOpenNpcDelivery() {
            // Arrange
            PlayerMock player = server.addPlayer("WayfindingViewer");
            Quest quest = Quest.builder()
                    .id(QuestId.of("deliver_logs"))
                    .name("Deliver Logs")
                    .method(Availability.DEFAULT)
                    .questType(QuestType.FARMING)
                    .objectives(List.of(new DeliveryObjective(
                            ObjectiveKey.of("logs"), "Deliver oak logs", NpcId.of("elin"), "oak_log", 4)))
                    .rewards(List.of(new ItemReward("excalibur", 1)))
                    .build();
            QuestMenuMockBukkitFixture fixture = new QuestMenuMockBukkitFixture(plugin, List.of(quest));
            fixture.registerMenuClickListener(server, plugin);
            fixture.rewardItems.put(EXCALIBUR);
            fixture.npcs.put(npc("elin", "Elin"));
            fixture.questStatusStore.put(player.getUniqueId(), quest.id(), QuestStatus.ACTIVE);
            fixture.progress.put(player.getUniqueId(), quest.id(), Map.of("logs", 0));
            QuestDetailMenu menu = menu(player, quest, fixture);

            // Act
            menu.open(player);

            // Assert
            assertThat(plainName(openTop(player).getItem(22))).contains("Deliver oak logs");
            assertThat(openTop(player).getItem(31).getType()).isEqualTo(Material.NETHERITE_SWORD);
            assertThat(plainName(openTop(player).getItem(51))).contains("Show the way");

            // Act
            dispatchClick(player, 51, ClickType.LEFT, 4);

            // Assert
            assertThat(fixture.wayfinder.status(player.getUniqueId())).isPresent();
            assertThat(fixture.events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(1);
        }
    }

    private QuestDetailMenu menu(
            PlayerMock player, Quest quest, QuestMenuMockBukkitFixture fixture) {
        return new QuestDetailMenu(player, quest.id(), Optional.empty(), new EmptyParentMenu(),
                fixture.questMenus);
    }

    private void dispatchClick(
            PlayerMock player, int rawSlot, ClickType clickType, int ticks) {
        var event = click(player, rawSlot, clickType);
        assertThat(event.isCancelled()).isTrue();
        server.getScheduler().performTicks(ticks);
    }

    private static NpcDefinition npc(String id, String name) {
        return new NpcDefinition(NpcId.of(id), name, List.of(), "world", 30, 64, 40, 0);
    }

    private static final class EmptyParentMenu extends AdventaraMenu {

        private EmptyParentMenu() {
            super(net.kyori.adventure.text.Component.text("Parent"));
        }

        @Override
        protected void draw() {
        }
    }
}
