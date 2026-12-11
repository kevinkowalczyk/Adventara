package io.github.kevinkowalczyk.adventara.quest.bukkit.menu.npc;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.QuestMenuMockBukkitFixture;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NpcQuestMenuMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class Acceptance {

        @Test
        void lockedOfferCanBeAcceptedWithOneShiftClickAtTheNpc() {
            // Arrange
            PlayerMock player = server.addPlayer("NpcVisitor");
            Quest offer = Quest.builder()
                    .id(QuestId.of("talk_to_elin"))
                    .name("Meet Elin")
                    .method(Availability.DEFAULT)
                    .questType(QuestType.FARMING)
                    .objectives(List.of(new BlockObjective(
                            ObjectiveKey.of("logs"), "Gather logs", BlockKey.minecraft("oak_log"), 3)))
                    .requirements(List.of(new TalkToNpcRequirement(NpcId.of("elin"))))
                    .build();
            QuestMenuMockBukkitFixture fixture = new QuestMenuMockBukkitFixture(plugin, List.of(offer));
            fixture.registerMenuClickListener(server, plugin);
            fixture.questStatusStore.put(player.getUniqueId(), offer.id(), QuestStatus.LOCKED);
            NpcQuestMenu menu = new NpcQuestMenu(player, NpcId.of("elin"), "Elin", fixture.npcMenus);

            // Act
            menu.open(player);

            // Assert
            assertThat(openTop(player).getSize()).isEqualTo(54);
            assertThat(openTop(player).getItem(10).getType()).isEqualTo(Material.OAK_LOG);
            assertThat(plainName(openTop(player).getItem(10))).contains("Meet Elin");
            assertThat(plainLore(openTop(player).getItem(10)))
                    .anyMatch(line -> line.contains("Accept"));

            // Act
            dispatchClick(player, 10, ClickType.SHIFT_LEFT);

            // Assert
            assertThat(fixture.events.eventsOf(NpcInteractionEvent.class))
                    .singleElement()
                    .satisfies(event -> {
                        assertThat(event.getPlayer()).isEqualTo(player.getUniqueId());
                        assertThat(event.getQuestId()).isEqualTo(QuestId.of("talk_to_elin"));
                        assertThat(event.getNpcId()).isEqualTo(NpcId.of("elin"));
                    });
            assertThat(openTop(player).getHolder()).isSameAs(menu);
        }
    }

    @Nested
    class Delivery {

        @Test
        void activeDeliveryIsOfferedAndOneShiftClickCallsTheObjectiveAndShowsFeedback() {
            // Arrange
            PlayerMock player = server.addPlayer("DeliveryVisitor");
            Quest delivery = Quest.builder()
                    .id(QuestId.of("deliver_apples"))
                    .name("Deliver Apples")
                    .method(Availability.DEFAULT)
                    .questType(QuestType.FARMING)
                    .objectives(List.of(new DeliveryObjective(
                            ObjectiveKey.of("apples"), "Deliver apples", NpcId.of("elin"), "apple", 5)))
                    .build();
            QuestMenuMockBukkitFixture fixture = new QuestMenuMockBukkitFixture(
                    plugin, List.of(delivery));
            fixture.registerMenuClickListener(server, plugin);
            fixture.questStatusStore.put(player.getUniqueId(), delivery.id(), QuestStatus.ACTIVE);
            fixture.deliveryReadiness.put(player.getUniqueId(), "apple", 3);
            fixture.deliveries.resultFor("apples", DeliveryResult.SUCCESS);
            NpcQuestMenu menu = new NpcQuestMenu(player, NpcId.of("elin"), "Elin", fixture.npcMenus);

            // Act
            menu.open(player);

            // Assert
            assertThat(openTop(player).getItem(10).getType()).isEqualTo(Material.APPLE);
            assertThat(plainName(openTop(player).getItem(10))).contains("Deliver Apples");
            assertThat(plainLore(openTop(player).getItem(10)))
                    .anyMatch(line -> line.contains("3 / 5 Apple"));
            assertThat(plainLore(openTop(player).getItem(10)))
                    .anyMatch(line -> line.contains("Deliver"));

            // Act
            dispatchClick(player, 10, ClickType.SHIFT_LEFT);

            // Assert
            assertThat(fixture.deliveries.calls()).containsExactly(
                    new QuestMenuMockBukkitFixture.DeliveryCall(
                            player.getUniqueId(), NpcId.of("elin"), QuestId.of("deliver_apples"), ObjectiveKey.of("apples")));
            assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextActionBar()))
                    .isEqualTo("Items delivered.");
            assertThat(openTop(player).getHolder()).isSameAs(menu);
        }
    }

    private void dispatchClick(PlayerMock player, int rawSlot, ClickType clickType) {
        var event = click(player, rawSlot, clickType);
        assertThat(event.isCancelled()).isTrue();
        server.getScheduler().performTicks(2);
    }
}
