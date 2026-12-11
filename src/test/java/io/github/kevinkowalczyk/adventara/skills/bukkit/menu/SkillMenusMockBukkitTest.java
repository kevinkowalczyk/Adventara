package io.github.kevinkowalczyk.adventara.skills.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.AbilityCardModel;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillCardModel;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillDetailView;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillLevelRoad;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card.SkillRoadTile;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MenuTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitMenuTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingSkillMenuController;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SkillMenusMockBukkitTest extends MockBukkitMenuTestBase {

    @Nested
    class Overview {

        @Test
        void showsTotalsAndOpensSelectedSkillFromInventoryClick() {
            // Arrange
            var player = server.addPlayer("SkillViewer");
            MenuNavigator navigator = MenuTestSupport.navigator();
            RecordingSkillMenuController controller = new RecordingSkillMenuController();
            SkillCardModel card = new SkillCardModel(SkillType.COMBAT, "Combat · Level 4",
                    "minecraft:diamond_sword", Lore.empty());
            SkillOverviewMenu menu = new SkillOverviewMenu(
                    player, navigator, List.of(card), 4, controller);

            // Act
            menu.open(player);

            // Assert
            assertThat(openTop(player).getItem(13).getType()).isEqualTo(Material.EXPERIENCE_BOTTLE);
            assertThat(plainName(openTop(player).getItem(13))).contains("4");
            assertThat(openTop(player).getItem(22).getType()).isEqualTo(Material.DIAMOND_SWORD);

            // Act
            click(player, 22, ClickType.LEFT);

            // Assert
            assertThat(controller.actions()).containsExactly("openDetail:COMBAT");
        }
    }

    @Nested
    class Detail {

        @Test
        void rendersAbilitiesLevelRoadAndRoutesActivationAndPageClicks() {
            // Arrange
            var player = server.addPlayer("SkillDetailViewer");
            MenuNavigator navigator = MenuTestSupport.navigator();
            RecordingSkillMenuController controller = new RecordingSkillMenuController();
            List<AbilityCardModel> abilities = java.util.stream.IntStream.rangeClosed(1, 8)
                    .mapToObj(index -> new AbilityCardModel(
                            index == 8 ? AbilityType.TREE_FELLER : AbilityType.SUPER_BREAKER,
                            index == 4 ? "Super Breaker"
                                    : index == 8 ? "Page Two Ability" : "Ability " + index,
                            "minecraft:clock", Lore.empty(), index == 4, false))
                    .toList();
            List<SkillRoadTile> tiles = java.util.stream.IntStream.rangeClosed(1, 15)
                    .mapToObj(level -> new SkillRoadTile(level, "minecraft:lime_stained_glass_pane",
                            Lore.empty(), false, level == 1))
                    .toList();
            SkillLevelRoad road = new SkillLevelRoad(0, 1, tiles);
            SkillDetailMenu menu = new SkillDetailMenu(player, navigator,
                    new SkillDetailView(SkillType.MINING, abilities, road), controller);

            // Act
            menu.open(player);

            // Assert
            assertThat(openTop(player).getItem(13).getType()).isEqualTo(Material.CLOCK);
            assertThat(plainName(openTop(player).getItem(2))).contains("Mining");
            assertThat(openTop(player).getItem(19).getType())
                    .isEqualTo(Material.LIME_STAINED_GLASS_PANE);
            assertThat(openTop(player).getItem(50).getType()).isEqualTo(Material.SPECTRAL_ARROW);
            assertThat(plainName(openTop(player).getItem(46))).contains("All skills");

            // Act
            click(player, 13, ClickType.SHIFT_LEFT);
            click(player, 51, ClickType.LEFT);

            // Assert
            assertThat(plainName(openTop(player).getItem(13))).contains("Page Two Ability");

            // Act
            click(player, 50, ClickType.LEFT);
            click(player, 46, ClickType.LEFT);

            // Assert
            assertThat(controller.actions()).containsExactly(
                    "activate:SUPER_BREAKER", "refresh:1", "openOverview:" + player.getUniqueId());
        }
    }
}
