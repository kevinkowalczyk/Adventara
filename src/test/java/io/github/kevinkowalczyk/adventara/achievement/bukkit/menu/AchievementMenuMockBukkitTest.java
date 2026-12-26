package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementEntry;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card.AchievementMenuTexts;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MenuTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitMenuTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingAchievementMenuController;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;

class AchievementMenuMockBukkitTest extends MockBukkitMenuTestBase {

    @Test
    void showsAnEmptyStateOnAServerWithoutAchievements() {
        // Arrange
        var player = server.addPlayer("AchievementViewer");
        AchievementMenu menu = new AchievementMenu(player, MenuTestSupport.navigator(),
                new RecordingAchievementMenuController(), ZoneId.of("UTC"));
        menu.open(player);

        // Act
        menu.update(new AchievementOverview(true, List.of()));

        // Assert
        assertThat(plainName(openTop(player).getItem(31))).contains(AchievementMenuTexts.NO_ACHIEVEMENTS);
    }

    @Test
    void overviewRendersCategoryStatusAndPagedCardsThroughInventoryClicks() {
        // Arrange
        var player = server.addPlayer("AchievementViewer");
        RecordingAchievementMenuController controller = new RecordingAchievementMenuController();
        AchievementMenu menu = new AchievementMenu(player, MenuTestSupport.navigator(), controller,
                ZoneId.of("UTC"));

        // Act
        menu.open(player);

        // Assert
        assertThat(plainName(openTop(player).getItem(22))).contains(AchievementMenuTexts.LOADING);

        // Arrange
        List<AchievementEntry> entries = java.util.stream.IntStream.rangeClosed(1, 30)
                .mapToObj(index -> {
                    String category = index <= 25 ? "General" : "Story";
                    boolean unlocked = index % 3 == 0;
                    boolean prerequisitesMet = index % 3 == 1;
                    Achievement definition = new Achievement("Achievement " + index, "A goal",
                            category, AchievementRank.BRONZE, index,
                            new QuestRequirements.Completed(index), Set.of());
                    return new AchievementEntry("achievement_" + index, definition, index,
                            prerequisitesMet, unlocked ? Instant.EPOCH : null);
                }).toList();

        // Act
        menu.update(new AchievementOverview(true, entries));

        // Assert
        assertThat(plainName(openTop(player).getItem(1))).contains("All");
        assertThat(plainName(openTop(player).getItem(2))).contains("General");
        assertThat(plainName(openTop(player).getItem(19))).contains("Achievement 1");

        // Act
        click(player, 3, ClickType.LEFT);

        // Assert
        assertThat(plainName(openTop(player).getItem(19))).contains("Achievement 26");

        // Act
        click(player, 2, ClickType.LEFT);

        // Assert
        assertThat(plainName(openTop(player).getItem(19))).contains("Achievement 1");

        // Act
        click(player, 1, ClickType.LEFT);

        // Assert
        assertThat(openTop(player).getItem(50).getType())
                .isEqualTo(org.bukkit.Material.SPECTRAL_ARROW);

        // Act
        click(player, 50, ClickType.LEFT);

        // Assert
        assertThat(plainName(openTop(player).getItem(49))).contains("Page 2 / 2");
        assertThat(plainName(openTop(player).getItem(19))).contains("Achievement 22");

        // Act
        click(player, 46, ClickType.LEFT);

        // Assert
        assertThat(plainName(openTop(player).getItem(19))).contains("Achievement 1");
        assertThat(plainName(openTop(player).getItem(20))).doesNotContain("Achievement 2");

        // Act
        click(player, 46, ClickType.LEFT);

        // Assert
        assertThat(plainName(openTop(player).getItem(19))).contains("Achievement 2");

        // Act
        click(player, 46, ClickType.LEFT);

        // Assert
        assertThat(plainName(openTop(player).getItem(19))).contains("Achievement 3");

        // Act
        click(player, 46, ClickType.RIGHT);

        // Assert
        assertThat(plainName(openTop(player).getItem(19))).contains("Achievement 2");

        // Act
        player.closeInventory();

        // Assert
        assertThat(controller.actions()).containsExactly("close:" + player.getUniqueId());
    }
}
