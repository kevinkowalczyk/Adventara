package io.github.kevinkowalczyk.adventara.quest.bukkit.menu.journal;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.detail.QuestDetailMenu;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.QuestMenuMockBukkitFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class QuestJournalMenuMockBukkitTest extends MockBukkitTestBase {

    @Test
    void activeQuestCardRendersCurrentObjectiveProgress() {
        PlayerMock player = server.addPlayer("ActiveJournalViewer");
        Quest activeQuest = quest("active_logs", "Active Logs", 5);
        QuestMenuMockBukkitFixture fixture = new QuestMenuMockBukkitFixture(
                plugin, List.of(activeQuest));
        fixture.questStatusStore.put(player.getUniqueId(), activeQuest.id(), QuestStatus.ACTIVE);
        fixture.progress.put(player.getUniqueId(), activeQuest.id(), Map.of("logs", 2));

        new QuestJournalMenu(player, fixture.questMenus).open(player);

        assertThat(openTop(player).getItem(10).getType()).isEqualTo(Material.OAK_LOG);
        assertThat(plainName(openTop(player).getItem(10))).contains("Active Logs");
        assertThat(plainLore(openTop(player).getItem(10)))
                .anyMatch(line -> line.contains("In progress"));
        assertThat(plainLore(openTop(player).getItem(10)))
                .anyMatch(line -> line.contains("2 / 5"));
    }

    @Test
    void journalRendersTabsCardsToolbarAndRoutesShiftAcceptClaimAndPaginationClicks() {
        PlayerMock player = server.addPlayer("JournalViewer");
        List<Quest> definitions = new ArrayList<>();
        Quest claimQuest = quest("claim_logs", "A Claim Quest");
        definitions.add(claimQuest);
        for (int index = 0; index < 28; index++) {
            definitions.add(quest("ready_" + index, "Ready " + String.format("%02d", index)));
        }
        Quest acceptQuest = quest("accept_logs", "Available Quest");
        definitions.add(acceptQuest);

        QuestMenuMockBukkitFixture fixture = new QuestMenuMockBukkitFixture(plugin, definitions);
        fixture.registerMenuClickListener(server, plugin);
        for (Quest definition : definitions) {
            QuestStatus status = definition == acceptQuest
                    ? QuestStatus.UNLOCKED
                    : QuestStatus.READY;
            fixture.questStatusStore.put(player.getUniqueId(), definition.id(), status);
            if (status == QuestStatus.READY) {
                fixture.progress.put(player.getUniqueId(), definition.id(), Map.of("logs", 1));
            }
        }
        QuestJournalMenu menu = new QuestJournalMenu(player, fixture.questMenus);
        menu.open(player);

        assertThat(openTop(player).getSize()).isEqualTo(54);
        assertThat(plainName(openTop(player).getItem(1))).contains("Ready & Active");
        assertThat(openTop(player).getItem(10).getType()).isEqualTo(Material.OAK_LOG);
        assertThat(plainName(openTop(player).getItem(46))).contains("Everything");
        assertThat(plainName(openTop(player).getItem(49))).contains("Page 1 / 2");
        assertThat(plainName(openTop(player).getItem(51))).contains("Next steps");
        assertThat(plainName(openTop(player).getItem(53))).contains("Close");

        dispatchClick(player, 10, ClickType.LEFT);
        assertThat(openTop(player).getHolder()).isInstanceOf(QuestDetailMenu.class);
        dispatchClick(player, 45, ClickType.LEFT);
        assertThat(openTop(player).getHolder()).isSameAs(menu);
        dispatchClick(player, 46, ClickType.RIGHT);
        assertThat(plainName(openTop(player).getItem(46))).contains("Side quests");
        dispatchClick(player, 46, ClickType.LEFT);
        assertThat(plainName(openTop(player).getItem(46))).contains("Everything");

        dispatchClick(player, 50, ClickType.LEFT);
        assertThat(plainName(openTop(player).getItem(49))).contains("Page 2 / 2");
        assertThat(plainName(openTop(player).getItem(10))).contains("Ready 27");

        dispatchClick(player, 48, ClickType.LEFT);
        dispatchClick(player, 10, ClickType.SHIFT_LEFT);
        assertThat(fixture.events.eventsOf(QuestInteractionEvent.class))
                .extracting(QuestInteractionEvent::getQuestId)
                .containsExactly(QuestId.of("claim_logs"));

        dispatchClick(player, 2, ClickType.LEFT);
        assertThat(plainName(openTop(player).getItem(1))).contains("Ready & Active");
        assertThat(plainName(openTop(player).getItem(2))).contains("Available");
        assertThat(openTop(player).getItem(2).getItemMeta().getEnchantmentGlintOverride()).isTrue();
        assertThat(plainName(openTop(player).getItem(10))).contains("Available Quest");
        dispatchClick(player, 10, ClickType.SHIFT_LEFT);
        assertThat(fixture.events.eventsOf(QuestInteractionEvent.class))
                .extracting(QuestInteractionEvent::getQuestId)
                .containsExactly(QuestId.of("claim_logs"), QuestId.of("accept_logs"));
    }

    @Disabled(
            "MockBukkit: Objective.numberFormat is unsupported in QuestSidebar tracker refresh")
    @Test
    void rightClickOnActiveQuestTracksItOnTheSidebar() {
        PlayerMock player = server.addPlayer("TrackingViewer");
        Quest trackable = quest("trackable", "Trackable Quest");
        QuestMenuMockBukkitFixture fixture = new QuestMenuMockBukkitFixture(
                plugin, List.of(trackable));
        fixture.registerMenuClickListener(server, plugin);
        fixture.questStatusStore.put(player.getUniqueId(), trackable.id(), QuestStatus.ACTIVE);
        QuestJournalMenu menu = new QuestJournalMenu(player, fixture.questMenus);
        menu.open(player);

        dispatchClick(player, 10, ClickType.RIGHT);

        assertThat(fixture.tracker.trackedQuests(player.getUniqueId()).pinned())
                .containsExactly(trackable.id());
    }

    private void dispatchClick(PlayerMock player, int rawSlot, ClickType clickType) {
        var event = click(player, rawSlot, clickType);
        assertThat(event.isCancelled()).isTrue();
        server.getScheduler().performTicks(2);
    }

    private static Quest quest(String id, String name) {
        return quest(id, name, 1);
    }

    private static Quest quest(String id, String name, int requiredLogs) {
        return Quest.builder()
                .id(QuestId.of(id))
                .name(name)
                .method(Availability.DEFAULT)
                .questType(QuestType.FARMING)
                .objectives(List.of(new BlockObjective(
                        ObjectiveKey.of("logs"), "Chop logs", BlockKey.minecraft("oak_log"), requiredLogs)))
                .build();
    }
}
