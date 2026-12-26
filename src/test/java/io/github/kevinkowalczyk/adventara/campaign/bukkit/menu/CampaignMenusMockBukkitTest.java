package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuLayout;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignCardModel;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStepCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignMenuTexts;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignPathNodeCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.detail.CampaignDetailMenu;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.overview.CampaignOverviewMenu;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignDetailView;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignOverviewView;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view.CampaignPathView;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MenuTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitMenuTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingCampaignMenuController;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CampaignMenusMockBukkitTest extends MockBukkitMenuTestBase {

    @Nested
    class Overview {

        @Test
        void rendersFourStatusTabsAndRoutesCardClickKinds() {
            // Arrange
            var player = server.addPlayer("StoryReader");
            MenuNavigator navigator = MenuTestSupport.navigator();
            RecordingCampaignMenuController controller = new RecordingCampaignMenuController();
            CampaignCardModel inProgress = card("tracked", CampaignStatus.IN_PROGRESS, true);
            CampaignCardModel available = card("new_story", CampaignStatus.AVAILABLE, false);
            CampaignCardModel completed = card("complete_story", CampaignStatus.COMPLETED, false);
            CampaignCardModel locked = card("locked_story", CampaignStatus.LOCKED, false);
            CampaignOverviewMenu menu = new CampaignOverviewMenu(player, null, navigator,
                    new CampaignOverviewView(List.of(inProgress, available, completed, locked)),
                    controller);

            // Act
            menu.open(player);

            // Assert
            assertThat(plainName(openTop(player).getItem(1))).contains("In progress");
            assertThat(plainName(openTop(player).getItem(2))).contains("Available");
            assertThat(plainName(openTop(player).getItem(3))).contains("Completed");
            assertThat(plainName(openTop(player).getItem(4))).contains("Locked");
            assertThat(plainName(openTop(player).getItem(10))).contains("Tracked story");

            // Act
            click(player, 10, ClickType.RIGHT);
            click(player, 3, ClickType.LEFT);

            // Assert
            assertThat(plainName(openTop(player).getItem(10))).contains("Completed story");

            // Act
            click(player, 10, ClickType.LEFT);
            click(player, 10, ClickType.RIGHT);
            click(player, 4, ClickType.LEFT);

            // Assert
            assertThat(plainName(openTop(player).getItem(10))).contains("Locked story");

            // Act
            click(player, 10, ClickType.LEFT);
            click(player, 10, ClickType.RIGHT);
            click(player, 2, ClickType.LEFT);

            // Assert
            assertThat(plainName(openTop(player).getItem(10))).contains("Available story");

            // Act
            click(player, 10, ClickType.LEFT);
            click(player, 10, ClickType.RIGHT);

            // Assert
            assertThat(controller.actions()).containsExactly(
                    "startOrTrack:tracked", "openStory:complete_story", "openStory:locked_story",
                    "openStory:new_story", "startOrTrack:new_story");
        }
    }

    @Nested
    class WithoutCampaigns {

        private final CampaignMenuController controller = new CampaignMenuController(
                MenuTestSupport.navigator(), player -> List.of(), null, null, new CampaignStateQueryService(new InMemoryCampaignLogRepository()),
                null, null, null, null, null, MenuTestSupport.feedback(), new RecordingSidebar());

        @Test
        void overviewAndTrackedStoryShowThatThereAreNone() {
            // Arrange
            var player = server.addPlayer("StoryReader");

            // Act
            controller.openOverview(player, null);
            String overview = plainName(openTop(player).getItem(MenuLayout.slot(2, 4)));
            controller.openTracked(player, null);
            String tracked = plainName(openTop(player).getItem(MenuLayout.slot(2, 4)));

            // Assert
            assertThat(overview).contains(CampaignMenuTexts.NO_CAMPAIGNS);
            assertThat(tracked).contains(CampaignMenuTexts.NO_CAMPAIGNS);
        }

        @Test
        void hubShowsThatThereAreNone() {
            // Arrange
            var player = java.util.UUID.randomUUID();
            var hubBanner = new CampaignHubBanner(new CampaignStateQueryService(new InMemoryCampaignLogRepository()),
                    new InMemoryCampaignRepository(List.of(), java.util.Set.of()), null, null, null, null);

            // Act
            var summary = controller.summary(player);
            var banner = hubBanner.banner(player);

            // Assert
            assertThat(String.join(" ", summary.plainLines())).contains(CampaignMenuTexts.NO_CAMPAIGNS);
            assertThat(String.join(" ", banner.lore().plainLines())).contains(CampaignMenuTexts.NO_CAMPAIGNS);
            assertThat(banner.focus()).isFalse();
        }
    }

    @Nested
    class Detail {

        @Test
        void showsPathSpoilersGuidanceAndPaginationAndDispatchesClicks() {
            // Arrange
            var player = server.addPlayer("PathReader");
            MenuNavigator navigator = MenuTestSupport.navigator();
            RecordingCampaignMenuController controller = new RecordingCampaignMenuController();
            controller.sidebarPresence(SidebarPresence.HIDDEN);
            RecordingSidebar sidebar = new RecordingSidebar();
            List<CampaignPathNodeCard> nodes = List.of(
                    node("quest_1", "First Quest", "★", true, false),
                    node("", "???", "◇", false, true),
                    node("quest_3", "Third Quest", "✦", false, false),
                    node("quest_4", "Fourth Quest", "✦", false, false),
                    node("quest_5", "Fifth Quest", "✦", false, false));
            List<CampaignGuidanceStepCard> steps = java.util.stream.IntStream.rangeClosed(1, 8)
                    .mapToObj(index -> step("quest_" + index, actionFor(index)))
                    .toList();
            CampaignDetailView view = new CampaignDetailView(
                    Optional.of(CampaignId.of("story")), Optional.of("Main Story"),
                    Optional.of(CampaignStatus.IN_PROGRESS), true, List.of(),
                    Optional.of(new CampaignPathView("Chapter I", nodes)), steps, Optional.empty());
            CampaignDetailMenu menu = new CampaignDetailMenu(player, null, navigator, view,
                    controller, sidebar);

            // Act
            menu.open(player);

            // Assert
            assertThat(plainName(openTop(player).getItem(12))).contains("???");
            assertThat(openTop(player).getItem(10).getType()).isNotEqualTo(Material.AIR);
            assertThat(plainName(openTop(player).getItem(28))).contains("Claim");
            assertThat(openTop(player).getItem(50).getType()).isEqualTo(Material.SPECTRAL_ARROW);
            assertThat(plainName(openTop(player).getItem(47))).contains("On");

            // Act
            click(player, 10, ClickType.LEFT);
            click(player, 28, ClickType.LEFT);
            click(player, 29, ClickType.LEFT);
            click(player, 30, ClickType.LEFT);
            click(player, 30, ClickType.SHIFT_LEFT);
            click(player, 31, ClickType.LEFT);
            click(player, 32, ClickType.LEFT);
            click(player, 33, ClickType.LEFT);
            click(player, 46, ClickType.LEFT);
            click(player, 17, ClickType.LEFT);
            click(player, 50, ClickType.LEFT);
            click(player, 47, ClickType.LEFT);

            // Assert
            assertThat(controller.actions()).contains(
                    "openQuest:quest_1", "performStep:quest_1", "performStep:quest_2",
                    "performStep:quest_3", "waypointTo:quest_3", "performStep:quest_4",
                    "performStep:quest_5", "performStep:quest_6", "trackOrUntrack");
            assertThat(plainName(openTop(player).getItem(10))).contains("Fifth Quest");
            // The second guidance page holds only step 8, centered in row 3 at slot 31.
            assertThat(plainName(openTop(player).getItem(31))).contains("Accept quest_8");
            assertThat(plainName(openTop(player).getItem(28))).isEmpty();
            assertThat(sidebar.enabled(player)).isFalse();
        }
    }

    private static CampaignCardModel card(String id, CampaignStatus status, boolean tracked) {
        String title = switch (status) {
            case IN_PROGRESS -> "Tracked story";
            case AVAILABLE -> "Available story";
            case COMPLETED -> "Completed story";
            case LOCKED -> "Locked story";
        };
        return new CampaignCardModel(
                CampaignId.of(id), title, status, "minecraft:filled_map", List.of("A short tale."),
                1, 3, "1 / 3 quests", Optional.of("Next quest"), List.of(), tracked);
    }

    private static CampaignPathNodeCard node(String id, String title, String symbol,
            boolean glint, boolean hidden) {
        String icon = hidden ? "minecraft:gray_stained_glass_pane" : "minecraft:compass";
        return new CampaignPathNodeCard(
                hidden ? Optional.empty() : Optional.of(QuestId.of(id)), title, icon, symbol, glint, hidden);
    }

    private static CampaignGuidanceStepCard step(String quest, CampaignGuidanceAction action) {
        String title = action == CampaignGuidanceAction.CLAIM_REWARD
                ? "Claim rewards of " + quest : "Accept " + quest;
        return new CampaignGuidanceStepCard(QuestId.of(quest), action, "minecraft:chest", title,
                List.of(), action == CampaignGuidanceAction.CLAIM_REWARD,
                action == CampaignGuidanceAction.TRACK_OBJECTIVES
                        ? Optional.of(new GuidanceLocation("world", 12, 64, 14))
                        : Optional.empty(), Optional.empty());
    }

    private static CampaignGuidanceAction actionFor(int index) {
        return switch (index) {
            case 1 -> CampaignGuidanceAction.CLAIM_REWARD;
            case 2 -> CampaignGuidanceAction.ACCEPT_FROM_JOURNAL;
            case 3 -> CampaignGuidanceAction.TRACK_OBJECTIVES;
            case 4 -> CampaignGuidanceAction.UNLOCK_AT_NPC;
            case 5 -> CampaignGuidanceAction.ACCEPT_AT_NPC;
            case 6 -> CampaignGuidanceAction.ACCEPT_IN_DIALOGUE;
            default -> CampaignGuidanceAction.ACCEPT_FROM_JOURNAL;
        };
    }

    private static final class RecordingSidebar implements GuidanceSidebarControl {
        private boolean enabled = true;

        @Override
        public boolean enabled(Player player) {
            return enabled;
        }

        @Override
        public void setEnabled(Player player, boolean value) {
            enabled = value;
        }
    }
}
